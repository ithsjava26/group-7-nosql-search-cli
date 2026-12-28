package com.example.search;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Chunker {

    private final int chunkSize;
    private final int overlap;

    public Chunker() {
        this(SearchConfig.chunkSize(), SearchConfig.chunkOverlap());
    }

    public Chunker(int chunkSize, int overlap) {
        if (chunkSize <= 0) {
            throw new IllegalArgumentException("chunkSize should be greater than 0");
        }
        if (overlap < 0 || overlap >= chunkSize) {
            throw new IllegalArgumentException("overlap should be between 0 and chunkSize - 1");
        }
        this.chunkSize = chunkSize;
        this.overlap = overlap;
    }

    public List<String> chunk(String text) {
        List<String> chunks = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return chunks;
        }
        String[] words = text.trim().split("\\s+");

        int step = chunkSize - overlap;
        int start = 0;
        while (true) {
            int end = Math.min(start + chunkSize, words.length);
            chunks.add(String.join(" ", Arrays.copyOfRange(words, start, end)));
            if (end == words.length) {
                break;
            }
            start += step;
        }
        return chunks;
    }
}
