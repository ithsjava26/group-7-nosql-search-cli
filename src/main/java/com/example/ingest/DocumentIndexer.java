package com.example.ingest;

import org.bson.types.ObjectId;

/**
 * Called for every new or changed document, just before it is saved. This is where chunking and embedding plug in.
 * An implementation must replace any chunks it already has for the same documentId.
 * If it throws, the document is not saved, so the next import tries again.
 */
@FunctionalInterface
public interface DocumentIndexer {

    void index(ObjectId documentId, SourceDocument document);
}
