package com.yyc.demo.controller;

import com.yyc.demo.service.KafkaMessageService;
import com.yyc.demo.vo.KafkaMessageRequest;
import com.yyc.demo.vo.KafkaSendResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Kafka 消息发送与消费查询接口。
 *
 * @author ycyin
 */
@Api(tags = "Kafka 消息")
@RestController
public class KafkaController {

    private final KafkaMessageService kafkaMessageService;

    public KafkaController(KafkaMessageService kafkaMessageService) {
        this.kafkaMessageService = kafkaMessageService;
    }

    /**
     * 保留原项目接口，发送消息到 app.kafka.topic（默认 TOPIC_Y）。
     */
    @ApiOperation(value = "发送 Kafka 消息（路径参数）", notes = "消息发送成功并收到 broker 确认后返回 topic、partition、offset")
    @GetMapping("/send/{input}")
    public KafkaSendResult sendFoo(@PathVariable String input) {
        return kafkaMessageService.send(input);
    }

    @ApiOperation(value = "发送 Kafka 消息（JSON 请求体）")
    @PostMapping("/kafka/messages")
    public KafkaSendResult send(@RequestBody @Valid KafkaMessageRequest request) {
        return kafkaMessageService.send(request.getMessage());
    }

    @ApiOperation(value = "查看当前实例已消费的 Kafka 消息", notes = "内存中最多保留最近 100 条，用于验证消费者已收到消息")
    @GetMapping("/kafka/messages")
    public Map<String, Object> messages() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("topic", kafkaMessageService.getTopic());
        result.put("totalReceived", kafkaMessageService.totalReceived());
        result.put("messages", kafkaMessageService.recentMessages());
        return result;
    }

    @ApiOperation(value = "Kafka 监听器 ID", notes = "@KafkaListener id 为 webGroup，消费者组由 KAFKA_CONSUMER_GROUP 配置")
    @GetMapping("/kafka/listener")
    public Map<String, Object> listener() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("listenerId", "webGroup");
        result.put("topic", kafkaMessageService.getTopic());
        return result;
    }
}
