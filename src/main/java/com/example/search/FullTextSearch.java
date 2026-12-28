package com.example.search;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.*;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

public class FullTextSearch {

    private final MongoCollection<Document> chunks;

    public FullTextSearch(MongoCollection<Document> chunks) {
        this.chunks = chunks;
        ensureTextIndex(SearchConfig.textLanguage());
    }

    public List<SearchResult> search(String query, int limit) {
        List<SearchResult> results = new ArrayList<>();
        if (query == null || query.isBlank()) {
            return results;
        }
        chunks.find(Filters.text(query))
                .projection(Projections.fields(
                        Projections.include(Fields.CHUNK_DOCUMENT_ID, Fields.CHUNK_INDEX, Fields.CHUNK_TEXT),
                        Projections.metaTextScore("score")))
                .sort(Sorts.metaTextScore("score"))
                .limit(limit)
                .map(doc -> new SearchResult(
                        doc.getString(Fields.CHUNK_DOCUMENT_ID),
                        doc.getInteger(Fields.CHUNK_INDEX, 0),
                        doc.getString(Fields.CHUNK_TEXT),
                        doc.getDouble("score")
                ))
                .into(results);

        return results;
    }

    private void ensureTextIndex(String language) {
        List<String> staleIndexes = new ArrayList<>();

        for (Document index : chunks.listIndexes()) {
            boolean isTextIndex = index.containsKey("weights");
            if (isTextIndex && !language.equals(index.getString("default_language"))) {
                staleIndexes.add(index.getString("name"));
            }
        }
        for (String name : staleIndexes) {
            chunks.dropIndex(name);
        }
        chunks.createIndex(Indexes.text(Fields.CHUNK_TEXT), new IndexOptions().defaultLanguage(language));
    }
}
