# NoSQL Search CLI

- Java version 27
- `pom.xml` has dependencies added
- `docker-compose.yml` in repo
- mongodb://localhost:27017/?directConnection=true (the directConnection part is needed)

## Setup

Start:
```bash
docker compose up -d
```

Pull the embedding model (only needed once):
```bash
docker exec nosql-ollama ollama pull nomic-embed-text
```

Check that it worked:
```bash
docker compose ps
docker exec nosql-redis redis-cli ping
```

## Importing documents

Run `com.example.Main`, then:
```
import path/to/file.md
import path/to/folder
```

- Only UTF-8 `.txt` and `.md` files up to 10 MB are imported. Folders include their subfolders.
- Documents are stored in the `documents` collection of the `searchcli` database with `path`, `filename`, `content`, `contentHash` (SHA-256) and `importedAt`.
- Unchanged files and duplicate content are skipped. Changed files are updated.
- For chunking and embeddings, implement `DocumentIndexer` and pass it to `ImportService` in `Main`.

## Stopping and resetting

Stop (keeping the data):
```bash
docker compose down
```

Stop (deleting the data):
```bash
docker compose down -v
```