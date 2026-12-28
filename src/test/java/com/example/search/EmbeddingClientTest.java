package com.example.search;

import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class EmbeddingClientTest {

    private static final String OLLAMA_URL = "http://localhost:11434";

    private static boolean ollamaIsRunning() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("localhost", 11434), 500);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Test
    void embed_withRunningOllama_returns768() {
        // Arrange
        assumeTrue(ollamaIsRunning(), "Ollama is not running, skipping");
        EmbeddingClient cli = new EmbeddingClient(OLLAMA_URL, "nomic-embed-text");

        // Act
        List<Double> emb = cli.embed("hello world!");

        // Assert
        assertEquals(768, emb.size());
    }

    @Test
    void embed_withWrongModel_throwsWithHttpStatus() {
        // Arrange
        assumeTrue(ollamaIsRunning(), "Ollama is not running, skipping");

        // Act
        EmbeddingClient cli = new EmbeddingClient(OLLAMA_URL, "wrong-model-embed-text");
        RuntimeException exception = assertThrows(RuntimeException.class, () -> cli.embed("hello world!"));

        // Assert
        assertTrue(exception.getMessage().contains("404"));
    }

    @Test
    void embed_whenOllamaNotRunning_throwsReadableMeaage() {
        // Arrange
        EmbeddingClient cli = new EmbeddingClient("http://localhost:1", "nomic-embed-text");

        // Act
        RuntimeException exception = assertThrows(RuntimeException.class, () -> cli.embed("hello world!"));

        // Assert
        assertTrue(exception.getMessage().contains("Is it running?"));
    }
}