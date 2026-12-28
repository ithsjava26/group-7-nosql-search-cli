package com.example.ingest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DocumentLoaderTest {

    private final DocumentLoader loader = new DocumentLoader();

    @TempDir
    Path folder;

    @Test
    void load_onSingleFile_returnsContentAndHash() throws IOException {
        // Arrange
        Path file = Files.writeString(folder.resolve("a.txt"), "abc");

        // Act
        DocumentLoader.Result result = loader.load(file);

        // Assert
        SourceDocument document = result.documents().getFirst();
        assertEquals("a.txt", document.filename());
        assertEquals("abc", document.content());
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", document.contentHash());
    }

    @Test
    void load_onFolder_includesSubfoldersAndSkipsOtherTypes() throws IOException {
        // Arrange
        Files.writeString(folder.resolve("a.TXT"), "one");
        Path subfolder = Files.createDirectory(folder.resolve("sub"));
        Files.writeString(subfolder.resolve("b.md"), "two");
        Files.writeString(folder.resolve("c.pdf"), "three");

        // Act
        DocumentLoader.Result result = loader.load(folder);

        // Assert
        assertEquals(2, result.documents().size());
        assertEquals(1, result.skipped().size());
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void load_onJunction_readsFilesInTargetFolder() throws IOException, InterruptedException {
        // Arrange: a junction can be created without administrator rights, unlike a symbolic link
        Path target = Files.createDirectory(folder.resolve("target"));
        Files.writeString(target.resolve("a.txt"), "abc");
        Path junction = folder.resolve("junction");
        new ProcessBuilder("cmd", "/c", "mklink", "/J", junction.toString(), target.toString())
                .start()
                .waitFor();

        // Act
        DocumentLoader.Result result = loader.load(junction);

        // Assert
        assertEquals(target.resolve("a.txt").toRealPath().toString(), result.documents().getFirst().path());
        Files.delete(junction);
    }

    @Test
    void load_onBlankFile_skipsFile() throws IOException {
        // Arrange
        Files.writeString(folder.resolve("blank.txt"), "  \n ");

        // Act
        DocumentLoader.Result result = loader.load(folder);

        // Assert
        assertTrue(result.documents().isEmpty());
        assertEquals("file is empty", result.skipped().getFirst().reason());
    }

    @Test
    void load_onInvalidUtf8_skipsFile() throws IOException {
        // Arrange
        Files.write(folder.resolve("broken.txt"), new byte[]{(byte) 0xC3, (byte) 0x28});

        // Act
        DocumentLoader.Result result = loader.load(folder);

        // Assert
        assertTrue(result.documents().isEmpty());
        assertEquals("not valid UTF-8 text", result.skipped().getFirst().reason());
    }

    @Test
    void load_onFileWithByteOrderMark_removesIt() throws IOException {
        // Arrange
        Path file = Files.writeString(folder.resolve("bom.txt"), "\uFEFFhello");

        // Act
        DocumentLoader.Result result = loader.load(file);

        // Assert
        assertEquals("hello", result.documents().getFirst().content());
    }

    @Test
    void load_onTooLargeFile_skipsFile() throws IOException {
        // Arrange
        Files.writeString(folder.resolve("big.txt"), "a".repeat(10 * 1024 * 1024 + 1));

        // Act
        DocumentLoader.Result result = loader.load(folder);

        // Assert
        assertTrue(result.documents().isEmpty());
        assertEquals("file is larger than 10 MB", result.skipped().getFirst().reason());
    }

    @Test
    void load_onMissingPath_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> loader.load(folder.resolve("missing.txt")));
    }
}
