package com.example.cache;

import redis.clients.jedis.Jedis;

import java.util.List;

public class CacheRepository {

    private static final String REDIS_HOST = "localhost";
    private static final int REDIS_PORT = 6379;

    private Jedis jedis;

    public CacheRepository() {
        this.jedis = new Jedis(REDIS_HOST, REDIS_PORT);
    }

    public CacheRepository(Jedis jedis) {
        this.jedis = jedis;
    }

    public String get(String key) {
        return jedis.get(key);
    }

    public void increment(String key) {
        jedis.incr(key);
    }

    public void setListWithTTL(String key, int ttl, List<String> value) {
        jedis.lpush(key, value.toArray(new String[0]));
        jedis.expire(key, ttl);
    }

    public List<String> listRange(String key, int start, int stop) {
        return jedis.lrange(key, start, stop);
    }

    public void listPush(String key, String value) {
        jedis.lpush(key, value);
    }

    public void listTrim(String key, int start, int stop) {
        jedis.ltrim(key, start, stop);
    }
}
