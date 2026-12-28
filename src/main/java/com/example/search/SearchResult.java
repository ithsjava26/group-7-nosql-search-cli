package com.example.search;

public record SearchResult(String documentId, int chunkIndex, String text, double score) {
}
