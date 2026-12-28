package com.example.search;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class SearchConfig {
    private static final Properties properties = new Properties();

    static {
        try (InputStream inputStream = SearchConfig.class.getClassLoader().getResourceAsStream("search.properties")) {
            if (inputStream == null) {
                throw new FileNotFoundException("Property file 'search.properties' not found in the classpath");
            }
            properties.load(inputStream);
        } catch (IOException e) {
            throw new ExceptionInInitializerError("Failed to load properties file: " + e.getMessage());
        }
    }

    private SearchConfig() {}

    public static String textLanguage() {
        return properties.getProperty("text.language", "english");
    }

    public static String embeddingModel() {
        return properties.getProperty("embedding.model", "nomic-embed-text");
    }

    public static int embeddingDimensions() {
        return Integer.parseInt(properties.getProperty("embedding.dimensions", "768"));
    }

    public static int chunkSize() {
        return Integer.parseInt(properties.getProperty("chunk.size", "300"));
    }

    public static int chunkOverlap() {
        return Integer.parseInt(properties.getProperty("chunk.overlap", "40"));
    }

}
