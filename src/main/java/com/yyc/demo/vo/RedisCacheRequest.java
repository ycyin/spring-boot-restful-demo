package com.yyc.demo.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;

/**
 * Redis 写入缓存请求
 */
@ApiModel("Redis写入缓存请求")
public class RedisCacheRequest {

    @NotBlank(message = "key不能为空")
    @ApiModelProperty(value = "缓存键", example = "demo:greeting", required = true)
    private String key;

    @NotBlank(message = "value不能为空")
    @ApiModelProperty(value = "缓存值", example = "hello redis", required = true)
    private String value;

    @Min(value = 1, message = "ttlSeconds必须大于0")
    @ApiModelProperty(value = "过期时间（秒），不传表示永不过期", example = "60")
    private Long ttlSeconds;

    public RedisCacheRequest() {
    }

    public RedisCacheRequest(String key, String value, Long ttlSeconds) {
        this.key = key;
        this.value = value;
        this.ttlSeconds = ttlSeconds;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public Long getTtlSeconds() {
        return ttlSeconds;
    }

    public void setTtlSeconds(Long ttlSeconds) {
        this.ttlSeconds = ttlSeconds;
    }
}
