package com.yyc.demo.controller;

import com.yyc.demo.config.NacosDemoProperties;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Nacos 配置中心与服务发现验证接口。
 */
@Api(tags = "Nacos 配置与发现")
@RestController
@RequestMapping("/nacos")
public class NacosController {

    private final NacosDemoProperties nacosDemoProperties;
    private final Environment environment;
    private final ObjectProvider<DiscoveryClient> discoveryClientProvider;
    private final String applicationName;

    public NacosController(NacosDemoProperties nacosDemoProperties,
                           Environment environment,
                           ObjectProvider<DiscoveryClient> discoveryClientProvider,
                           @Value("${spring.application.name:spring-boot-restful-demo}") String applicationName) {
        this.nacosDemoProperties = nacosDemoProperties;
        this.environment = environment;
        this.discoveryClientProvider = discoveryClientProvider;
        this.applicationName = applicationName;
    }

    @ApiOperation(value = "查看 Nacos 配置中心加载结果",
            notes = "message 来自 demo.nacos.message；在 Nacos 中修改 spring-boot-restful-demo.yaml 后会自动刷新")
    @GetMapping("/config")
    public Map<String, Object> config() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("enabled", environment.getProperty("spring.cloud.nacos.config.enabled", Boolean.class, false));
        result.put("serverAddr", environment.getProperty("spring.cloud.nacos.config.server-addr", ""));
        result.put("namespace", environment.getProperty("spring.cloud.nacos.config.namespace", ""));
        result.put("group", environment.getProperty("spring.cloud.nacos.config.group", "DEFAULT_GROUP"));
        result.put("dataId", applicationName + ".yaml");
        result.put("message", nacosDemoProperties.getMessage());
        return result;
    }

    @ApiOperation(value = "查看 Nacos 服务发现结果",
            notes = "返回当前实例注册信息、Nacos 中已注册的服务列表以及当前服务的实例列表")
    @GetMapping("/discovery")
    public Map<String, Object> discovery() {
        Map<String, Object> result = new LinkedHashMap<>();
        boolean enabled = environment.getProperty("spring.cloud.nacos.discovery.enabled", Boolean.class, false);
        result.put("enabled", enabled);
        result.put("serverAddr", environment.getProperty("spring.cloud.nacos.discovery.server-addr", ""));
        result.put("namespace", environment.getProperty("spring.cloud.nacos.discovery.namespace", ""));
        result.put("group", environment.getProperty("spring.cloud.nacos.discovery.group", "DEFAULT_GROUP"));
        result.put("serviceId", applicationName);
        if (!enabled) {
            result.put("available", false);
            result.put("reason", "Nacos 服务发现未启用");
            return result;
        }

        DiscoveryClient discoveryClient = discoveryClientProvider.getIfAvailable();
        if (discoveryClient == null) {
            result.put("available", false);
            result.put("reason", "DiscoveryClient 未启用");
            return result;
        }

        try {
            List<String> services = discoveryClient.getServices();
            List<Map<String, Object>> instances = new ArrayList<>();
            for (ServiceInstance instance : discoveryClient.getInstances(applicationName)) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("serviceId", instance.getServiceId());
                item.put("host", instance.getHost());
                item.put("port", instance.getPort());
                item.put("uri", String.valueOf(instance.getUri()));
                item.put("metadata", instance.getMetadata());
                instances.add(item);
            }
            result.put("available", true);
            result.put("services", services);
            result.put("instances", instances);
        } catch (Exception e) {
            result.put("available", false);
            result.put("error", rootMessage(e));
        }
        return result;
    }

    private String rootMessage(Throwable throwable) {
        Throwable root = throwable;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getMessage() != null ? root.getMessage() : root.getClass().getSimpleName();
    }
}
