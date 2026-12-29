package com.yyc.demo.vo;

/**
 * Redis 缓存查询/写入结果
 */
public class RedisCacheEntry {

    private final String key;
    private final String value;
    private final boolean exists;
    /**
     * 剩余过期秒数：-1 表示永不过期，-2 表示 key 不存在，null 表示未查询
     */
    private final Long ttlSeconds;

    public RedisCacheEntry(String key, String value, boolean exists, Long ttlSeconds) {
        this.key = key;
        this.value = value;
        this.exists = exists;
        this.ttlSeconds = ttlSeconds;
    }

    public String getKey() {
        return key;
    }

    public String getValue() {
        return value;
    }

    public boolean isExists() {
        return exists;
    }

    public Long getTtlSeconds() {
        return ttlSeconds;
    }
}
