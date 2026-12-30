package com.yyc.demo.service;

import com.yyc.demo.exception.ApiException;
import com.yyc.demo.vo.KafkaReceivedMessage;
import com.yyc.demo.vo.KafkaSendResult;
import com.yyc.demo.vo.ResponseCode;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Kafka 消息发送与消费演示。
 */
@Service
public class KafkaMessageService {

    private static final Logger log = LoggerFactory.getLogger(KafkaMessageService.class);

    /**
     * 内存中最多保留的消费记录条数
     */
    private static final int MAX_RECEIVED_MESSAGES = 100;

    private final KafkaTemplate<Object, Object> kafkaTemplate;
    private final String topic;
    private final long sendTimeoutMs;

    private final Deque<KafkaReceivedMessage> receivedMessages = new ConcurrentLinkedDeque<>();
    private final AtomicLong receivedCount = new AtomicLong();

    public KafkaMessageService(KafkaTemplate<Object, Object> kafkaTemplate,
                               @Value("${app.kafka.topic:TOPIC_Y}") String topic,
                               @Value("${app.kafka.send-timeout-ms:5000}") long sendTimeoutMs) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
        this.sendTimeoutMs = sendTimeoutMs;
    }

    /**
     * 同步等待 Kafka broker 确认，返回分区和 offset。
     */
    public KafkaSendResult send(String message) {
        try {
            SendResult<Object, Object> result = kafkaTemplate.send(topic, message)
                    .get(sendTimeoutMs, TimeUnit.MILLISECONDS);
            return new KafkaSendResult(result.getRecordMetadata().topic(),
                    result.getRecordMetadata().partition(),
                    result.getRecordMetadata().offset(),
                    message);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(ResponseCode.API_CALL_FAILED, "Kafka 消息发送被中断");
        } catch (ExecutionException | TimeoutException e) {
            throw new ApiException(ResponseCode.API_CALL_FAILED,
                    "Kafka 消息发送失败: " + rootMessage(e));
        } catch (RuntimeException e) {
            throw new ApiException(ResponseCode.API_CALL_FAILED,
                    "Kafka 消息发送失败: " + rootMessage(e));
        }
    }

    /**
     * 监听演示 topic，消费结果保存在内存中，可通过 GET /kafka/messages 查看。
     */
    @KafkaListener(id = "webGroup", topics = "${app.kafka.topic:TOPIC_Y}",
            autoStartup = "${app.kafka.listener-auto-startup:false}")
    public void listen(ConsumerRecord<String, String> record) {
        log.info("Kafka 收到消息 topic={}, partition={}, offset={}, value={}",
                record.topic(), record.partition(), record.offset(), record.value());
        receivedMessages.addFirst(new KafkaReceivedMessage(record.topic(), record.partition(),
                record.offset(), record.value(), Instant.now()));
        receivedCount.incrementAndGet();
        while (receivedMessages.size() > MAX_RECEIVED_MESSAGES) {
            receivedMessages.pollLast();
        }
    }

    /**
     * 最近的消费记录，最新的在前。
     */
    public List<KafkaReceivedMessage> recentMessages() {
        return new ArrayList<>(receivedMessages);
    }

    public long totalReceived() {
        return receivedCount.get();
    }

    public String getTopic() {
        return topic;
    }

    private String rootMessage(Throwable throwable) {
        Throwable root = throwable;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getMessage() != null ? root.getMessage() : root.getClass().getSimpleName();
    }
}
