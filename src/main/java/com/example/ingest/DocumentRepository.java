package com.example.ingest;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;

import java.util.Date;
import java.util.Optional;

public class DocumentRepository {

    public record StoredDocument(ObjectId id, String path, String contentHash) {
    }

    private final MongoCollection<Document> collection;

    public DocumentRepository(MongoDatabase database) {
        this.collection = database.getCollection("documents");
        collection.createIndex(Indexes.ascending("path"), new IndexOptions().unique(true));
        collection.createIndex(Indexes.ascending("contentHash"));
    }

    public Optional<StoredDocument> findByPath(String path) {
        return findFirst(Filters.eq("path", path));
    }

    public Optional<StoredDocument> findByContentHash(String contentHash) {
        return findFirst(Filters.eq("contentHash", contentHash));
    }

    /** Inserts the document, or replaces the one that already has this id */
    public void save(ObjectId id, SourceDocument document) {
        Document stored = new Document("_id", id)
                .append("path", document.path())
                .append("filename", document.filename())
                .append("content", document.content())
                .append("contentHash", document.contentHash())
                .append("importedAt", new Date());
        collection.replaceOne(Filters.eq("_id", id), stored, new ReplaceOptions().upsert(true));
    }

    private Optional<StoredDocument> findFirst(Bson filter) {
        return Optional.ofNullable(collection.find(filter).first())
                .map(found -> new StoredDocument(
                        found.getObjectId("_id"), found.getString("path"), found.getString("contentHash")));
    }
}
