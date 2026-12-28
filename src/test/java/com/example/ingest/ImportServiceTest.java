package com.example.ingest;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ImportServiceTest {

    private static final String MONGO_URI =
            "mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=3000";

    @TempDir
    Path folder;

    private final List<ObjectId> indexed = new ArrayList<>();
    private MongoClient client;
    private MongoDatabase database;
    private ImportService service;

    private static boolean mongoIsRunning() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("localhost", 27017), 500);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @BeforeEach
    void setUp() {
        assumeTrue(mongoIsRunning(), "MongoDB is not running, skipping");
        client = MongoClients.create(MONGO_URI);
        // A separate database, so the tests never touch imported documents
        database = client.getDatabase("searchcli-test");
        database.drop();
        service = new ImportService(new DocumentRepository(database), (id, document) -> indexed.add(id));
    }

    @AfterEach
    void tearDown() {
        if (client != null) {
            database.drop();
            client.close();
        }
    }

    private List<Document> storedDocuments() {
        return database.getCollection("documents").find().into(new ArrayList<>());
    }

    @Test
    void importPath_onNewFile_savesContentAndMetadata() throws IOException {
        // Arrange
        Path file = Files.writeString(folder.resolve("a.txt"), "abc");

        // Act
        ImportService.Report report = service.importPath(file);

        // Assert
        assertEquals(1, report.count(ImportService.Status.IMPORTED));
        Document stored = storedDocuments().getFirst();
        assertEquals(file.toRealPath().toString(), stored.getString("path"));
        assertEquals("a.txt", stored.getString("filename"));
        assertEquals("abc", stored.getString("content"));
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                stored.getString("contentHash"));
        assertInstanceOf(Date.class, stored.get("importedAt"));
    }

    @Test
    void importPath_onSameFileAgain_isUnchanged() throws IOException {
        // Arrange
        Path file = Files.writeString(folder.resolve("a.txt"), "abc");
        service.importPath(file);

        // Act
        ImportService.Report report = service.importPath(file);

        // Assert
        assertEquals(1, report.count(ImportService.Status.UNCHANGED));
        assertEquals(1, storedDocuments().size());
        assertEquals(1, indexed.size());
    }

    @Test
    void importPath_onChangedFile_updatesSameDocument() throws IOException {
        // Arrange
        Path file = Files.writeString(folder.resolve("a.txt"), "old");
        service.importPath(file);
        ObjectId id = storedDocuments().getFirst().getObjectId("_id");
        Files.writeString(file, "new");

        // Act
        ImportService.Report report = service.importPath(file);

        // Assert
        assertEquals(1, report.count(ImportService.Status.UPDATED));
        assertEquals(1, storedDocuments().size());
        assertEquals("new", storedDocuments().getFirst().getString("content"));
        assertEquals(List.of(id, id), indexed);
    }

    @Test
    void importPath_onCopyOfStoredFile_isDuplicate() throws IOException {
        // Arrange
        Path original = Files.writeString(folder.resolve("a.txt"), "abc");
        service.importPath(original);
        Path copy = Files.copy(original, folder.resolve("copy.txt"));

        // Act
        ImportService.Report report = service.importPath(copy);

        // Assert
        assertEquals(1, report.count(ImportService.Status.DUPLICATE));
        assertEquals(original.toRealPath().toString(), report.outcomes().getFirst().duplicateOf());
        assertEquals(1, storedDocuments().size());
    }

    @Test
    void importPath_onFolder_importsAllValidFiles() throws IOException {
        // Arrange
        Files.writeString(folder.resolve("a.txt"), "one");
        Path subfolder = Files.createDirectory(folder.resolve("sub"));
        Files.writeString(subfolder.resolve("b.md"), "two");
        Files.writeString(folder.resolve("c.pdf"), "three");

        // Act
        ImportService.Report report = service.importPath(folder);

        // Assert
        assertEquals(2, report.count(ImportService.Status.IMPORTED));
        assertEquals(1, report.skipped().size());
        assertEquals(2, storedDocuments().size());
    }

    @Test
    void importPath_whenIndexerFails_savesNothing() throws IOException {
        // Arrange
        Path file = Files.writeString(folder.resolve("a.txt"), "abc");
        ImportService failing = new ImportService(new DocumentRepository(database), (id, document) -> {
            throw new IllegalStateException("embedding model is down");
        });

        // Act
        assertThrows(IllegalStateException.class, () -> failing.importPath(file));

        // Assert
        assertTrue(storedDocuments().isEmpty());
    }
}
