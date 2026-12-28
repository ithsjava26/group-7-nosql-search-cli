package com.example.search;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.SearchIndexModel;
import com.mongodb.client.model.SearchIndexType;
import com.mongodb.client.model.search.SearchPath;
import com.mongodb.client.model.search.VectorSearchOptions;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

public class VectorSearch {

    private static final String INDEX_NAME = "chunk_vector_index";

    private final MongoCollection<Document> chunks;
    private final EmbeddingClient embeddingClient;

    public VectorSearch(MongoCollection<Document> chunks, EmbeddingClient embeddingClient) {
        this.chunks = chunks;
        this.embeddingClient = embeddingClient;
        ensureVectorIndex(SearchConfig.embeddingDimensions());
    }

    private void ensureVectorIndex(int dimensions) {
        Document existing = findIndex();
        if (existing != null && !Integer.valueOf(dimensions).equals(dimensionsOf(existing))) {
            chunks.dropSearchIndex(INDEX_NAME);
            waitUntil(() -> findIndex() == null, "Old vector index to be removed");
            existing = null;
        }
        if (existing == null) {
            Document vectorFields = new Document("type", "vector")
                    .append("path", Fields.CHUNK_EMBEDDING)
                    .append("numDimensions", dimensions)
                    .append("similarity", "cosine");
            Document definition = new Document("fields", Collections.singletonList(vectorFields));
            SearchIndexModel searchIndexModel = new SearchIndexModel(INDEX_NAME, definition, SearchIndexType.vectorSearch());
            chunks.createSearchIndexes(Collections.singletonList(searchIndexModel));
        }

        waitUntil(() -> {
            Document index = findIndex();
            return index != null && index.getBoolean("queryable", false);
        }, "Vector index to become queryable");
    }

    public List<SearchResult> search(String query, int limit) {
        List<SearchResult> results = new ArrayList<>();
        if (query == null || query.isBlank()) {
            return results;
        }
        List<Double> queryVector = embeddingClient.embed(query);
        List<Bson> pipeline = List.of(
                Aggregates.vectorSearch(
                        SearchPath.fieldPath(Fields.CHUNK_EMBEDDING),
                        queryVector,
                        INDEX_NAME,
                        limit,
                        VectorSearchOptions.approximateVectorSearchOptions(limit * 10)),
                Aggregates.project(Projections.fields(
                        Projections.include(Fields.CHUNK_DOCUMENT_ID, Fields.CHUNK_INDEX, Fields.CHUNK_TEXT),
                        Projections.metaVectorSearchScore("score")
                        )
                )
        );
        chunks.aggregate(pipeline)
                .map(doc -> new SearchResult(
                        doc.getString(Fields.CHUNK_DOCUMENT_ID),
                        doc.getInteger(Fields.CHUNK_INDEX, 0),
                        doc.getString(Fields.CHUNK_TEXT),
                        doc.getDouble("score")
                ))
                .into(results);
        return results;
    }

    private Document findIndex() {
        for (Document index : chunks.listSearchIndexes()) {
            if (INDEX_NAME.equals(index.getString("name"))) {
                return index;
            }
        }
        return null;
    }

    private Integer dimensionsOf(Document index) {
        Document definition = index.get("latestDefinition", Document.class);
        if (definition == null) {
            return null;
        }
        List<Document> fields = definition.getList("fields", Document.class);
        if (fields == null) {
            return null;
        }
        for (Document field : fields) {
            if ("vector".equals(field.getString("type"))) {
                return field.getInteger("numDimensions");
            }
        }
        return null;
    }

    private void waitUntil(BooleanSupplier condition, String desc) {
        for (int i = 0; i < 60; i++) {
            if (condition.getAsBoolean()) {
                return;
            }
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Interrupted while waiting for " + desc, e);
            }
        }
        throw new RuntimeException("Timed out waiting for " + desc);
    }
}
