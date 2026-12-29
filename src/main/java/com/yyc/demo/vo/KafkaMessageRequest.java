package com.yyc.demo.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

import javax.validation.constraints.NotBlank;

/**
 * Kafka 发送消息请求
 */
@ApiModel("Kafka发送消息请求")
public class KafkaMessageRequest {

    @NotBlank(message = "message不能为空")
    @ApiModelProperty(value = "消息内容", example = "hello kafka", required = true)
    private String message;

    public KafkaMessageRequest() {
    }

    public KafkaMessageRequest(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
