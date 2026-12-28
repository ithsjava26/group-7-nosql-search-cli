package com.example.ingest;

import org.bson.types.ObjectId;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ImportService {

    public enum Status {
        IMPORTED, UPDATED, UNCHANGED, DUPLICATE
    }

    /** duplicateOf is the path of the already stored file, and is only set for DUPLICATE */
    public record Outcome(SourceDocument document, Status status, String duplicateOf) {
    }

    public record Report(List<Outcome> outcomes, List<DocumentLoader.SkippedFile> skipped) {

        public long count(Status status) {
            return outcomes.stream().filter(outcome -> outcome.status() == status).count();
        }
    }

    private final DocumentLoader loader = new DocumentLoader();
    private final DocumentRepository repository;
    private final DocumentIndexer indexer;

    public ImportService(DocumentRepository repository, DocumentIndexer indexer) {
        this.repository = repository;
        this.indexer = indexer;
    }

    public Report importPath(Path path) {
        DocumentLoader.Result loaded = loader.load(path);
        List<Outcome> outcomes = new ArrayList<>();
        for (SourceDocument document : loaded.documents()) {
            outcomes.add(store(document));
        }
        return new Report(outcomes, loaded.skipped());
    }

    private Outcome store(SourceDocument document) {
        Optional<DocumentRepository.StoredDocument> samePath = repository.findByPath(document.path());
        if (samePath.isPresent()) {
            if (samePath.get().contentHash().equals(document.contentHash())) {
                return new Outcome(document, Status.UNCHANGED, null);
            }
            save(samePath.get().id(), document);
            return new Outcome(document, Status.UPDATED, null);
        }

        Optional<DocumentRepository.StoredDocument> sameContent =
                repository.findByContentHash(document.contentHash());
        if (sameContent.isPresent()) {
            return new Outcome(document, Status.DUPLICATE, sameContent.get().path());
        }
        save(new ObjectId(), document);
        return new Outcome(document, Status.IMPORTED, null);
    }

    private void save(ObjectId id, SourceDocument document) {
        // Index before saving: a saved hash would make the next import skip a document that was never indexed
        indexer.index(id, document);
        repository.save(id, document);
    }
}
