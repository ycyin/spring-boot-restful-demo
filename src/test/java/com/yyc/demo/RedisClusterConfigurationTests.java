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
@ActiveProfiles({"test", "redis-cluster"})
class RedisClusterConfigurationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void clusterProfileCreatesClusterConnectionFactory() throws Exception {
        mockMvc.perform(get("/redis/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.configuredMode").value("cluster"))
                .andExpect(jsonPath("$.data.effectiveMode").value("cluster"))
                .andExpect(jsonPath("$.data.nodes", hasSize(6)))
                .andExpect(jsonPath("$.data.nodes", hasItem("127.0.0.1:7000")))
                .andExpect(jsonPath("$.data.maxRedirects").value(3));
    }
}
