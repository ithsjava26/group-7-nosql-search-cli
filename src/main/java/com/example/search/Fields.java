package com.example.search;

public final class Fields {
    private Fields() {}

    // Might change, to be agreed with the group
    public static final String DATABASE = "searchdb";
    public static final String DOCUMENTS = "documents";
    public static final String CHUNKS = "chunks";

    public static final String CHUNK_DOCUMENT_ID = "documentId";
    public static final String CHUNK_INDEX = "chunkIndex";
    public static final String CHUNK_TEXT = "chunkText";
    public static final String CHUNK_EMBEDDING = "chunkEmbedding";

    // Might change, assumed from part 1
    public static final String DOC_FILENAME = "fileName";
    public static final String DOC_CONTENT = "content";
}
