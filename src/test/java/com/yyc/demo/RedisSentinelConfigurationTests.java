package com.yyc.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "redis-sentinel"})
class RedisSentinelConfigurationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void sentinelProfileCreatesSentinelConnectionFactory() throws Exception {
        mockMvc.perform(get("/redis/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.configuredMode").value("sentinel"))
                .andExpect(jsonPath("$.data.effectiveMode").value("sentinel"))
                .andExpect(jsonPath("$.data.master").value("mymaster"))
                .andExpect(jsonPath("$.data.nodes", hasSize(2)))
                .andExpect(jsonPath("$.data.nodes", hasItem("127.0.0.1:26379")))
                .andExpect(jsonPath("$.data.nodes", hasItem("127.0.0.1:26380")));
    }
}
