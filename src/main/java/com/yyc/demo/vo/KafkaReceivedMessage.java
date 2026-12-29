package com.yyc.demo.vo;

import java.time.Instant;

/**
 * Kafka 消费者收到的消息（内存中保留最近若干条，用于演示和排查）
 */
public class KafkaReceivedMessage {

    private final String topic;
    private final int partition;
    private final long offset;
    private final String message;
    private final Instant receivedAt;

    public KafkaReceivedMessage(String topic, int partition, long offset, String message, Instant receivedAt) {
        this.topic = topic;
        this.partition = partition;
        this.offset = offset;
        this.message = message;
        this.receivedAt = receivedAt;
    }

    public String getTopic() {
        return topic;
    }

    public int getPartition() {
        return partition;
    }

    public long getOffset() {
        return offset;
    }

    public String getMessage() {
        return message;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }
}
