package com.example;

import com.example.cache.CacheService;
import com.example.ingest.DocumentLoader;
import com.example.ingest.DocumentRepository;
import com.example.ingest.ImportService;
import com.mongodb.MongoException;
import com.mongodb.MongoSocketException;
import com.mongodb.MongoTimeoutException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.Set;

public class Main {

    private static final String MONGO_URI =
            "mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=3000";
    private static final String DATABASE = "searchcli";
    private static final Set VALID_SEARCH_TYPES = Set.of("f", "v");
    private static final int SEARCH_RESULT_LENGTH = 5;

    private static final String HELP = """
            Commands:
              import <path>         Import a .txt/.md file or a folder
              search <query> <f/v>  Search using (f)ull text or (v)ector search
              history               Show search history
              stats                 Show search statistics
              help                  Show this help
              exit                  Quit""";

    public static void main(String[] args) {
        try (MongoClient client = MongoClients.create(MONGO_URI)) {
            DocumentRepository repository = new DocumentRepository(client.getDatabase(DATABASE));
            // The empty indexer is to be replaced by chunking and embedding
            ImportService importService = new ImportService(repository, (documentId, document) -> {
            });
            CacheService cacheService = new CacheService(SEARCH_RESULT_LENGTH);
            runCommands(importService, cacheService);
        } catch (MongoException e) {
            System.out.println("Could not connect to MongoDB. Start it with: docker compose up -d");
            System.exit(1);
        }
    }

    private static void runCommands(ImportService importService, CacheService cacheService) {
        Scanner scanner = new Scanner(System.in, System.getProperty("stdin.encoding", "UTF-8"));
        System.out.println(HELP);

        while (true) {
            System.out.print("> ");
            if (!scanner.hasNextLine()) {
                return;
            }
            String[] parts = scanner.nextLine().trim().split("\\s+", 3);
            String argument1 = parts.length > 1 ? parts[1] : "";
            String argument2 = parts.length > 2 ? parts[2] : "";

            switch (parts[0]) {
                case "" -> {
                }
                case "import" -> importFiles(importService, argument1);
                case "search" -> search(argument1, argument2, cacheService);
                case "history" -> showHistory(cacheService);
                case "stats" -> showStatistics(cacheService);
                case "help" -> System.out.println(HELP);
                case "exit" -> {
                    return;
                }
                default -> System.out.println("Unknown command: " + parts[0] + " (type help)");
            }
        }
    }

    private static void search(String query, String searchType, CacheService cacheService) {
        if(!VALID_SEARCH_TYPES.contains(searchType)) {
            System.out.println("Please enter a valid search type: (f/v)");
            return;
        }
        cacheService.incrementSearchCount();
        cacheService.saveToHistory(query);
        Optional<List<String>> cacheResult = cacheService.getFromCache(query);
        if(cacheResult.isPresent()) {
            printSearchResult(cacheResult.get());
            return;
        }

        List<String> result = null;
        switch (searchType) {
            case "v" -> result = vectorSearch(query);
            case "f" -> result = fullTextSearch(query);
        }
        printSearchResult(result);
        cacheService.saveToCache(query, result);
    }

    private static List<String> vectorSearch(String query) {
        // TODO: Vector search
        return null;
    }

    private static List<String> fullTextSearch(String query) {
        // TODO: Full text search
        return null;
    }

    private static void printSearchResult(List<String> result) {
        // TODO: Print search results
        System.out.println("=== RESULTS ===");
    }

    private static void showHistory(CacheService cacheService) {
        System.out.println("=== SEARCH HISTORY ===");
        List<String> history = cacheService.getHistory();
        for (int i = 0; i < history.size(); i++) {
            System.out.println((i + 1) + ". " + history.get(i));
        }
    }

    private static void showStatistics(CacheService cacheService) {
        System.out.println("\n=== STATISTICS ===");
        String searches = cacheService.getSearchCount();
        String hits = cacheService.getCacheHits();
        String misses = cacheService.getCacheMisses();
        System.out.println("Number of searches: " + searches);
        System.out.println("Cache-hits: " + hits);
        System.out.println("Cache-misses: " + misses);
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
