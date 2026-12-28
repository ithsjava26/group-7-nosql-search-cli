package com.example.ingest;

public record SourceDocument(String path, String filename, String content, String contentHash) {
}
