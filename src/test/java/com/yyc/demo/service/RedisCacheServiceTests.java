package com.yyc.demo.service;

import com.yyc.demo.exception.ApiException;
import com.yyc.demo.vo.RedisCacheEntry;
import com.yyc.demo.vo.RedisCacheRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.RedisConnectionFailureException;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RedisCacheServiceTests {

    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOperations;
    private RedisConnectionFactory connectionFactory;
    private RedisCacheService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        connectionFactory = mock(RedisConnectionFactory.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        service = new RedisCacheService(redisTemplate, connectionFactory, "standalone");
    }

    @Test
    void putWithTtlUsesSetExAndReturnsRemainingTtl() {
        when(redisTemplate.getExpire("demo:key", TimeUnit.SECONDS)).thenReturn(60L);

        RedisCacheEntry entry = service.put(new RedisCacheRequest("demo:key", "value", 60L));

        verify(valueOperations).set("demo:key", "value", 60L, TimeUnit.SECONDS);
        assertThat(entry.isExists()).isTrue();
        assertThat(entry.getValue()).isEqualTo("value");
        assertThat(entry.getTtlSeconds()).isEqualTo(60L);
    }

    @Test
    void putWithoutTtlNeverExpires() {
        when(redisTemplate.getExpire("demo:key", TimeUnit.SECONDS)).thenReturn(-1L);

        RedisCacheEntry entry = service.put(new RedisCacheRequest("demo:key", "value", null));

        verify(valueOperations).set("demo:key", "value");
        assertThat(entry.getTtlSeconds()).isEqualTo(-1L);
    }

    @Test
    void getMissingKeyReturnsExistsFalse() {
        when(valueOperations.get("missing")).thenReturn(null);

        RedisCacheEntry entry = service.get("missing");

        assertThat(entry.isExists()).isFalse();
        assertThat(entry.getValue()).isNull();
        assertThat(entry.getTtlSeconds()).isNull();
    }

    @Test
    void deleteReturnsWhetherKeyWasRemoved() {
        when(redisTemplate.delete("demo:key")).thenReturn(true);

        assertThat(service.delete("demo:key")).isTrue();
    }

    @Test
    void pingFailureIsWrappedInApiException() {
        when(connectionFactory.getConnection())
                .thenThrow(new RedisConnectionFailureException("Unable to connect to localhost:6379"));

        assertThatThrownBy(service::ping)
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Redis PING 失败")
                .hasMessageContaining("Unable to connect to localhost:6379");
    }
}
