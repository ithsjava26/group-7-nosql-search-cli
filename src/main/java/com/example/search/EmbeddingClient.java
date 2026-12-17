package com.example.search;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;


public class EmbeddingClient {
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final String baseUrl;
    private final String model;
    private final JsonMapper mapper = new JsonMapper();

    public EmbeddingClient(String baseUrl, String model) {
        this.baseUrl = baseUrl;
        this.model = model;
    }

    public List<Double> embed(String text) {
        ObjectNode node = mapper.createObjectNode();
        node.put("model", model);
        node.put("input", text);
        String body = mapper.writeValueAsString(node);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/embed"))
                .setHeader("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new RuntimeException("Ollama returned HTTP " + response.statusCode() + ": " + response.body());
            }
            JsonNode jsonNode = mapper.readTree(response.body());
            JsonNode firstEmbedding = jsonNode.path("embeddings").path(0);
            if (firstEmbedding.isMissingNode() || firstEmbedding.isEmpty()) {
                throw new RuntimeException("Unexpected response from Ollama: no embeddings found. Response body: " + response.body());
            }
            return mapper.convertValue(
                    firstEmbedding,
                    new TypeReference<List<Double>>() {}
            );
        } catch (IOException e) {
            throw new RuntimeException("Could not reach Ollama at " + baseUrl + ". Is it running?", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while waiting for Ollama", e);
        }
    }
}
