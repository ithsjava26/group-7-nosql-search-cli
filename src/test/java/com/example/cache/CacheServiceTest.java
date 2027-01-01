package com.example.cache;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CacheServiceTest {

    private CacheRepository repository;
    private CacheService service;

    @BeforeEach
    void setUp() {
        repository = mock(CacheRepository.class);
        service = new CacheService(2, repository);
    }

    @Test
    void testIncrementSearchCount() {
        service.incrementSearchCount();

        verify(repository).increment("search:count");
    }

    @Test
    void testGetHistory() {
        List<String> history = List.of("Java", "Redis");

        when(repository.listRange("recent:queries", 0, 19))
                .thenReturn(history);

        assertEquals(history, service.getHistory());
    }

    @Test
    void testGetSearchCount() {
        when(repository.get("search:count")).thenReturn("10");

        assertEquals("10", service.getSearchCount());
    }

    @Test
    void testGetCacheHits() {
        when(repository.get("cache:hits")).thenReturn("5");

        assertEquals("5", service.getCacheHits());
    }

    @Test
    void testGetCacheMisses() {
        when(repository.get("cache:misses")).thenReturn("3");

        assertEquals("3", service.getCacheMisses());
    }

    @Test
    void testSaveToCache() {
        List<String> results = List.of("Result 1", "Result 2");

        service.saveToCache("Java", results);

        verify(repository).setListWithTTL(
                "search:java", 600, results
        );
    }

    @Test
    void testSaveToHistory() {
        service.saveToHistory("Java");

        verify(repository).listPush("recent:queries", "Java");
        verify(repository).listTrim("recent:queries", 0, 19);
    }

    @Test
    void testGetFromCacheHit() {
        List<String> results = List.of("Result 1", "Result 2");

        when(repository.listRange("search:java", 0, 1))
                .thenReturn(results);

        Optional<List<String>> result =
                service.getFromCache("Java");

        assertEquals(Optional.of(results), result);

        verify(repository).increment("cache:hits");
        verify(repository, never()).increment("cache:misses");
    }

    @Test
    void testGetFromCacheMiss() {
        when(repository.listRange("search:java", 0, 1))
                .thenReturn(null);

        Optional<List<String>> result =
                service.getFromCache("Java");

        assertTrue(result.isEmpty());

        verify(repository).increment("cache:misses");
        verify(repository, never()).increment("cache:hits");
    }

    @Test
    void testQueryNormalization() {
        List<String> results = List.of("Result");

        when(repository.listRange("search:java", 0, 1))
                .thenReturn(results);

        service.getFromCache(" JAVA ");

        verify(repository).listRange("search:java", 0, 1);
    }

    @Test
    void testSearchResultLength() {
        CacheService customService = new CacheService(5, repository);

        when(repository.listRange("search:java", 0, 4))
                .thenReturn(List.of("A", "B"));

        customService.getFromCache("Java");

        verify(repository).listRange("search:java", 0, 4);
    }
}
