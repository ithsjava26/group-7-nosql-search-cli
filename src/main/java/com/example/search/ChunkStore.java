package com.example.search;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.List;

public class ChunkStore implements AutoCloseable {

    private final MongoClient mongoClient;
    private final MongoCollection<Document> chunks;

    public ChunkStore(String uri) {
        this.mongoClient = MongoClients.create(uri);
        MongoDatabase database = mongoClient.getDatabase(Fields.DATABASE);
        this.chunks = database.getCollection(Fields.CHUNKS);
    }

    public MongoCollection<Document> getChunks() {
        return chunks;
    }

    public void saveChunk(String documentId, int chunkIndex, String chunkText, List<Double> chunkEmbedding) {
        Document doc = new Document(Fields.CHUNK_DOCUMENT_ID, documentId)
                .append(Fields.CHUNK_INDEX, chunkIndex)
                .append(Fields.CHUNK_TEXT, chunkText)
                .append(Fields.CHUNK_EMBEDDING, chunkEmbedding);
        chunks.insertOne(doc);
    }

    public long deleteChunksForDocument(String documentId) {
        Bson filter = Filters.eq(Fields.CHUNK_DOCUMENT_ID, documentId);
        return chunks.deleteMany(filter).getDeletedCount();
    }

    @Override
    public void close() {
        mongoClient.close();
    }
}
