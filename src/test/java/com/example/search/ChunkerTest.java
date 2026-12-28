package com.example.search;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class ChunkerTest {

    private Chunker chunker;

    @BeforeEach
    void setUp() {
        chunker = new Chunker(40, 10);
    }

    @Test
    void chunk_onBlankText_returnsEmptyList() {
        // Arrange: chunker from setUp

        // Act
        List<String> chunks = chunker.chunk(" ");

        // Assert
        assertTrue(chunks.isEmpty());
    }

    @Test
    void chunk_onNullText_returnsEmptyList() {
        // Arrange: chunker from setUp

        // Act
        List<String> chunks = chunker.chunk(null);

        // Assert
        assertTrue(chunks.isEmpty());
    }

    @Test
    void chunk_onShortText_returnsOneChunk() {
        // Arrange: chunker from setUp

        // Act
        List<String> chunks = chunker.chunk("abc");

        // Assert
        assertEquals(1, chunks.size());
    }

    @Test
    void chunk_onLongText_chunkOneEndEqualsChunkTwoStart() {
        // Arrange: chunker from setUp

        // Act
        String text = String.join(" ", IntStream.range(0, 100).mapToObj(i -> "w" + i).toList());
        List<String> chunks = chunker.chunk(text);
        String[] chunkOneSplit = chunks.getFirst().trim().split("\\s+");
        String[] chunkTwoSplit = chunks.get(1).trim().split("\\s+");

        // Assert
        assertEquals(3, chunks.size());
        assertArrayEquals(Arrays.copyOfRange(chunkOneSplit, 30, 40), Arrays.copyOfRange(chunkTwoSplit, 0, 10));
        assertTrue(chunks.getLast().endsWith("w99"));
    }

    @Test
    void chunker_overlapLargerThanChunkSizeMinusOne_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new Chunker(10, 10));
    }

    @Test
    void chunk_negativeOverlap_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new Chunker(40, -10));
    }
}