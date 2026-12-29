package com.yyc.demo.service;

import com.yyc.demo.exception.ApiException;
import com.yyc.demo.vo.KafkaReceivedMessage;
import com.yyc.demo.vo.KafkaSendResult;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.util.concurrent.ListenableFuture;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KafkaMessageServiceTests {

    private KafkaTemplate<Object, Object> kafkaTemplate;
    private KafkaMessageService service;

    @BeforeEach
    void setUp() {
        kafkaTemplate = mock(KafkaTemplate.class);
        service = new KafkaMessageService(kafkaTemplate, "TOPIC_Y", 1000L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void sendWaitsForBrokerAckAndReturnsMetadata() throws Exception {
        ListenableFuture<SendResult<Object, Object>> future = mock(ListenableFuture.class);
        SendResult<Object, Object> sendResult = mock(SendResult.class);
        RecordMetadata metadata = new RecordMetadata(new TopicPartition("TOPIC_Y", 1), 0L, 2L, 0L, 0L, 0, 0);
        when(kafkaTemplate.send("TOPIC_Y", "hello")).thenReturn(future);
        when(future.get(1000L, TimeUnit.MILLISECONDS)).thenReturn(sendResult);
        when(sendResult.getRecordMetadata()).thenReturn(metadata);

        KafkaSendResult result = service.send("hello");

        assertThat(result.getTopic()).isEqualTo("TOPIC_Y");
        assertThat(result.getPartition()).isEqualTo(1);
        assertThat(result.getOffset()).isEqualTo(2L);
        assertThat(result.getMessage()).isEqualTo("hello");
    }

    @Test
    @SuppressWarnings("unchecked")
    void sendFailureIsWrappedInApiException() throws Exception {
        ListenableFuture<SendResult<Object, Object>> future = mock(ListenableFuture.class);
        when(kafkaTemplate.send("TOPIC_Y", "hello")).thenReturn(future);
        when(future.get(1000L, TimeUnit.MILLISECONDS))
                .thenThrow(new ExecutionException(new RuntimeException("broker unavailable")));

        assertThatThrownBy(() -> service.send("hello"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Kafka 消息发送失败")
                .hasMessageContaining("broker unavailable");
    }

    @Test
    void listenerKeepsLatestHundredMessages() {
        for (int i = 0; i < 105; i++) {
            service.listen(new ConsumerRecord<>("TOPIC_Y", 0, i, "key", "message-" + i));
        }

        assertThat(service.totalReceived()).isEqualTo(105L);
        assertThat(service.recentMessages()).hasSize(100);
        KafkaReceivedMessage latest = service.recentMessages().get(0);
        assertThat(latest.getMessage()).isEqualTo("message-104");
        assertThat(latest.getOffset()).isEqualTo(104L);
    }
}
