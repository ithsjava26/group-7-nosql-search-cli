package com.example;

import com.example.ingest.DocumentLoader;
import com.example.ingest.DocumentRepository;
import com.example.ingest.ImportService;
import com.mongodb.MongoException;
import com.mongodb.MongoSocketException;
import com.mongodb.MongoTimeoutException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;

import java.nio.file.Path;
import java.util.Scanner;

public class Main {

    private static final String MONGO_URI =
            "mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=3000";
    private static final String DATABASE = "searchcli";

    private static final String HELP = """
            Commands:
              import <path>   Import a .txt/.md file or a folder
              help            Show this help
              exit            Quit""";

    public static void main(String[] args) {
        try (MongoClient client = MongoClients.create(MONGO_URI)) {
            DocumentRepository repository = new DocumentRepository(client.getDatabase(DATABASE));
            // The empty indexer is to be replaced by chunking and embedding
            ImportService importService = new ImportService(repository, (documentId, document) -> {
            });
            runCommands(importService);
        } catch (MongoException e) {
            System.out.println("Could not connect to MongoDB. Start it with: docker compose up -d");
            System.exit(1);
        }
    }

    private static void runCommands(ImportService importService) {
        Scanner scanner = new Scanner(System.in, System.getProperty("stdin.encoding", "UTF-8"));
        System.out.println(HELP);

        while (true) {
            System.out.print("> ");
            if (!scanner.hasNextLine()) {
                return;
            }
            String[] parts = scanner.nextLine().trim().split("\\s+", 2);
            String argument = parts.length > 1 ? parts[1] : "";

            switch (parts[0]) {
                case "" -> {
                }
                case "import" -> importFiles(importService, argument);
                case "help" -> System.out.println(HELP);
                case "exit" -> {
                    return;
                }
                default -> System.out.println("Unknown command: " + parts[0] + " (type help)");
            }
        }
    }

    private static void importFiles(ImportService importService, String argument) {
        // Paths copied from Windows Explorer are wrapped in quotes
        String path = argument.replace("\"", "").trim();
        if (path.isEmpty()) {
            System.out.println("Usage: import <path>");
            return;
        }
        try {
            print(importService.importPath(Path.of(path)));
        } catch (MongoTimeoutException | MongoSocketException e) {
            System.out.println("Lost the connection to MongoDB. Start it with: docker compose up -d, "
                    + "then run the import again.");
        } catch (RuntimeException e) {
            System.out.println("Import failed: " + e.getMessage());
        }
    }

    private static void print(ImportService.Report report) {
        for (ImportService.Outcome outcome : report.outcomes()) {
            String line = outcome.status() + " " + outcome.document().path();
            if (outcome.status() == ImportService.Status.DUPLICATE) {
                line += " (same content as " + outcome.duplicateOf() + ")";
            }
            System.out.println(line);
        }
        for (DocumentLoader.SkippedFile file : report.skipped()) {
            System.out.println("SKIPPED " + file.path() + ": " + file.reason());
        }
        System.out.println(report.count(ImportService.Status.IMPORTED) + " imported, "
                + report.count(ImportService.Status.UPDATED) + " updated, "
                + report.count(ImportService.Status.UNCHANGED) + " unchanged, "
                + report.count(ImportService.Status.DUPLICATE) + " duplicate, "
                + report.skipped().size() + " skipped.");
    }
}
