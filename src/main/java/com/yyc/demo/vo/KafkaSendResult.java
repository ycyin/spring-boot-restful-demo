package com.yyc.demo.vo;

/**
 * Kafka 消息发送结果
 */
public class KafkaSendResult {

    private final String topic;
    private final int partition;
    private final long offset;
    private final String message;

    public KafkaSendResult(String topic, int partition, long offset, String message) {
        this.topic = topic;
        this.partition = partition;
        this.offset = offset;
        this.message = message;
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
}
