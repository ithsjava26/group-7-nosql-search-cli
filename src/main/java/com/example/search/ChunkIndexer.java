package com.example.search;

import java.util.List;

public class ChunkIndexer {

    private final Chunker chunker;
    private final EmbeddingClient embeddingClient;
    private final ChunkStore chunkStore;

    public ChunkIndexer(Chunker chunker, EmbeddingClient embeddingClient, ChunkStore chunkStore) {
        this.chunker = chunker;
        this.embeddingClient = embeddingClient;
        this.chunkStore = chunkStore;
    }

    // Returns the number of chunks stored
    public int indexDocument(String documentId, String text) {
        chunkStore.deleteChunksForDocument(documentId);
        List<String> chunks = chunker.chunk(text);
        int index = 0;
        for (String chunk : chunks) {
            List<Double>embedded = embeddingClient.embed(chunk);
            chunkStore.saveChunk(documentId, index, chunk, embedded);
            index++;
        }
        return chunks.size();
    }
}
