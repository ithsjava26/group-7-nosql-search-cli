package com.example.cache;

import org.junit.jupiter.api.Test;
import redis.clients.jedis.Jedis;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CacheRepositoryTest {

    private final Jedis jedis = mock(Jedis.class);
    private final CacheRepository repository =
            new CacheRepository(jedis);

    @Test
    void testGet() {
        when(jedis.get("key")).thenReturn("value");

        assertEquals("value", repository.get("key"));
    }

    @Test
    void testIncrement() {
        repository.increment("counter");

        verify(jedis).incr("counter");
    }

    @Test
    void testSetWithTTL() {
        List<String> values = List.of("Java", "Redis");

        repository.setListWithTTL("key", 600, values);

        verify(jedis).lpush("key", "Java", "Redis");
        verify(jedis).expire("key", 600);
    }

    @Test
    void testListRange() {
        List<String> expected = List.of("Java", "Redis");

        when(jedis.lrange("history", 0, 1))
                .thenReturn(expected);

        assertEquals(expected,
                repository.listRange("history", 0, 1));
    }

    @Test
    void testListPush() {
        repository.listPush("history", "Java");

        verify(jedis).lpush("history", "Java");
    }

    @Test
    void testListTrim() {
        repository.listTrim("history", 0, 19);

        verify(jedis).ltrim("history", 0, 19);
    }
}
