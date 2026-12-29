package com.yyc.demo.service;

import com.yyc.demo.exception.ApiException;
import com.yyc.demo.vo.RedisCacheEntry;
import com.yyc.demo.vo.RedisCacheRequest;
import com.yyc.demo.vo.ResponseCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisClusterConfiguration;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisNode;
import org.springframework.data.redis.connection.RedisSentinelConfiguration;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Redis 缓存读写演示。
 * <p>
 * 连接方式由激活的 profile 决定：redis-standalone（单节点）、redis-cluster（Cluster）、
 * redis-sentinel（哨兵），三者都由 Spring Boot 自动配置创建对应的 LettuceConnectionFactory。
 */
@Service
public class RedisCacheService {

    private final StringRedisTemplate redisTemplate;
    private final RedisConnectionFactory connectionFactory;
    private final String mode;

    public RedisCacheService(StringRedisTemplate redisTemplate,
                             RedisConnectionFactory connectionFactory,
                             @Value("${app.redis.mode:standalone}") String mode) {
        this.redisTemplate = redisTemplate;
        this.connectionFactory = connectionFactory;
        this.mode = mode;
    }

    public RedisCacheEntry put(RedisCacheRequest request) {
        try {
            if (request.getTtlSeconds() != null) {
                redisTemplate.opsForValue().set(request.getKey(), request.getValue(),
                        request.getTtlSeconds(), TimeUnit.SECONDS);
            } else {
                redisTemplate.opsForValue().set(request.getKey(), request.getValue());
            }
            Long ttl = redisTemplate.getExpire(request.getKey(), TimeUnit.SECONDS);
            return new RedisCacheEntry(request.getKey(), request.getValue(), true, ttl);
        } catch (DataAccessException e) {
            throw failure("Redis 写入缓存失败", e);
        }
    }

    public RedisCacheEntry get(String key) {
        try {
            String value = redisTemplate.opsForValue().get(key);
            if (value == null) {
                return new RedisCacheEntry(key, null, false, null);
            }
            Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
            return new RedisCacheEntry(key, value, true, ttl);
        } catch (DataAccessException e) {
            throw failure("Redis 读取缓存失败", e);
        }
    }

    public boolean delete(String key) {
        try {
            return Boolean.TRUE.equals(redisTemplate.delete(key));
        } catch (DataAccessException e) {
            throw failure("Redis 删除缓存失败", e);
        }
    }

    public String ping() {
        try (RedisConnection connection = connectionFactory.getConnection()) {
            return connection.ping();
        } catch (RuntimeException e) {
            throw failure("Redis PING 失败", e);
        }
    }

    /**
     * 返回当前实际生效的 Redis 模式与连接参数，不主动建立连接。
     */
    public Map<String, Object> info() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("configuredMode", mode);
        result.put("connectionFactory", connectionFactory.getClass().getName());

        if (connectionFactory instanceof LettuceConnectionFactory) {
            LettuceConnectionFactory factory = (LettuceConnectionFactory) connectionFactory;
            if (factory.getSentinelConfiguration() != null) {
                appendSentinelInfo(result, factory.getSentinelConfiguration());
            } else if (factory.getClusterConfiguration() != null) {
                appendClusterInfo(result, factory.getClusterConfiguration());
            } else if (factory.getStandaloneConfiguration() != null) {
                appendStandaloneInfo(result, factory.getStandaloneConfiguration());
            }
        }
        return result;
    }

    private void appendStandaloneInfo(Map<String, Object> result, RedisStandaloneConfiguration config) {
        result.put("effectiveMode", "standalone");
        result.put("host", config.getHostName());
        result.put("port", config.getPort());
        result.put("database", config.getDatabase());
    }

    private void appendClusterInfo(Map<String, Object> result, RedisClusterConfiguration config) {
        result.put("effectiveMode", "cluster");
        result.put("nodes", nodes(config.getClusterNodes()));
        result.put("maxRedirects", config.getMaxRedirects());
    }

    private void appendSentinelInfo(Map<String, Object> result, RedisSentinelConfiguration config) {
        result.put("effectiveMode", "sentinel");
        result.put("master", config.getMaster() != null ? config.getMaster().getName() : null);
        result.put("nodes", nodes(config.getSentinels()));
        result.put("database", config.getDatabase());
    }

    private List<String> nodes(Collection<RedisNode> redisNodes) {
        List<String> nodes = new ArrayList<>();
        if (redisNodes != null) {
            for (RedisNode node : redisNodes) {
                nodes.add(node.getHost() + ":" + node.getPort());
            }
        }
        return nodes;
    }

    private ApiException failure(String action, RuntimeException e) {
        return new ApiException(ResponseCode.API_CALL_FAILED, action + ": " + rootMessage(e));
    }

    private String rootMessage(Throwable throwable) {
        Throwable root = throwable;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getMessage() != null ? root.getMessage() : root.getClass().getSimpleName();
    }
}
