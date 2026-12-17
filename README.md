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

## Stopping and resetting

Stop (keeping the data):
```bash
docker compose down
```

Stop (deleting the data):
```bash
docker compose down -v
```