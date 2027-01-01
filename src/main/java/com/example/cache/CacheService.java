package com.example.cache;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CacheService {

    private static final int TTL = 600;
    private static final int HISTORY_LENGTH = 20;
    private static final String SEARCH_COUNT_KEY = "search:count";
    private static final String CACHE_KEY_PREFIX = "search:";
    private static final String CACHE_HITS_KEY = "cache:hits";
    private static final String CACHE_MISSES_KEY = "cache:misses";
    private static final String HISTORY_KEY = "recent:queries";

    private final CacheRepository cacheRepository;
    private final int searchResultLength;

    public CacheService(int searchResultLength) {
        this.cacheRepository = new CacheRepository();
        this.searchResultLength = searchResultLength;
    }

    public CacheService(int searchResultLength, CacheRepository cacheRepository) {
        this.cacheRepository = cacheRepository;
        this.searchResultLength = searchResultLength;
    }

    /**
     * Increment the search count
     */
    public void incrementSearchCount() {
        cacheRepository.increment(SEARCH_COUNT_KEY);
    }

    /**
     * Get the search history
     *
     * @return The search history
     */
    public List<String> getHistory() {
        return cacheRepository.listRange(HISTORY_KEY, 0, HISTORY_LENGTH - 1);
    }

    /**
     * Get the search count
     *
     * @return The search count
     */
    public String getSearchCount() {
        return cacheRepository.get(SEARCH_COUNT_KEY);
    }

    /**
     * Get the cache hits count
     *
     * @return The cache hits count
     */
    public String getCacheHits() {
        return cacheRepository.get(CACHE_HITS_KEY);
    }

    /**
     * Get the cache misses count
     *
     * @return The cache misses count
     */
    public String getCacheMisses() {
        return cacheRepository.get(CACHE_MISSES_KEY);
    }

    /**
     * Save the result in the cache
     *
     * @param query  The query to cache the result for
     * @param result The result to cache
     */
    public void saveToCache(String query, List<String> result) {
        cacheRepository.setListWithTTL(cacheKey(query), TTL, result != null ? result : new ArrayList<>());
    }

    /**
     * Save the query to search history
     *
     * @param query The query to save
     */
    public void saveToHistory(String query) {
        cacheRepository.listPush(HISTORY_KEY, query);
        cacheRepository.listTrim(HISTORY_KEY, 0, HISTORY_LENGTH - 1);
    }

    /**
     * Get the value stored in the cache for this query, if there is one
     * If an empty list is found in the database, the optional returned is empty
     *
     * @param query The query to get the cached result for
     * @return The cached result
     */
    public Optional<List<String>> getFromCache(String query) {
        List<String> cacheResult = cacheRepository.listRange(
                cacheKey(query), 0, searchResultLength - 1);
        Optional<List<String>> maybeCacheResult =
                cacheResult == null || cacheResult.isEmpty() ? Optional.empty() : Optional.of(cacheResult);
        if (maybeCacheResult.isEmpty()) {
            cacheRepository.increment(CACHE_MISSES_KEY);
        } else {
            cacheRepository.increment(CACHE_HITS_KEY);
        }
        return maybeCacheResult;
    }

    private String cacheKey(String query) {
        return CACHE_KEY_PREFIX + query.trim().toLowerCase();
    }
}
