package com.yyc.demo.controller;

import com.yyc.demo.service.RedisCacheService;
import com.yyc.demo.vo.RedisCacheEntry;
import com.yyc.demo.vo.RedisCacheRequest;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Redis 缓存读写与连接信息接口，支持单节点、Cluster、哨兵三种部署模式。
 */
@Api(tags = "Redis 缓存")
@RestController
@RequestMapping("/redis")
public class RedisController {

    private final RedisCacheService redisCacheService;

    public RedisController(RedisCacheService redisCacheService) {
        this.redisCacheService = redisCacheService;
    }

    @ApiOperation(value = "查看当前 Redis 连接模式与配置", notes = "不主动连接 Redis，用于确认单节点/Cluster/哨兵配置是否生效")
    @GetMapping("/info")
    public Map<String, Object> info() {
        return redisCacheService.info();
    }

    @ApiOperation(value = "PING Redis", notes = "验证当前 Redis 连接是否可用，正常返回 PONG")
    @GetMapping("/ping")
    public Map<String, Object> ping() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("result", redisCacheService.ping());
        result.put("info", redisCacheService.info());
        return result;
    }

    @ApiOperation(value = "写入缓存", notes = "ttlSeconds 可选，不传则永不过期；写入后返回剩余 TTL（-1 表示永不过期）")
    @PostMapping("/cache")
    public RedisCacheEntry put(@RequestBody @Valid RedisCacheRequest request) {
        return redisCacheService.put(request);
    }

    @ApiOperation(value = "读取缓存", notes = "key 不存在时 exists=false，不视为异常")
    @GetMapping("/cache/{key}")
    public RedisCacheEntry get(@PathVariable String key) {
        return redisCacheService.get(key);
    }

    @ApiOperation(value = "删除缓存", notes = "true 表示删除了已存在的 key，false 表示 key 不存在")
    @DeleteMapping("/cache/{key}")
    public Map<String, Object> delete(@PathVariable String key) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("key", key);
        result.put("deleted", redisCacheService.delete(key));
        return result;
    }
}
