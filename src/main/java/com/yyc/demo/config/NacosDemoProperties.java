package com.yyc.demo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

/**
 * Nacos 配置中心演示属性。
 * <p>
 * 在 Nacos 中创建 dataId 为 spring-boot-restful-demo.yaml（DEFAULT_GROUP）的配置：
 * <pre>
 * demo:
 *   nacos:
 *     message: hello from nacos
 * </pre>
 * 发布后无需重启，{@link RefreshScope} 会在配置变更时重新绑定该对象。
 */
@Component
@RefreshScope
@ConfigurationProperties(prefix = "demo.nacos")
public class NacosDemoProperties {

    /**
     * 本地兜底值，Nacos 中存在 demo.nacos.message 时会被覆盖
     */
    private String message = "local-fallback";

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
