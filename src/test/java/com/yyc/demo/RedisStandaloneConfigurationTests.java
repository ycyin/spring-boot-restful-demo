package com.yyc.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "redis-standalone"})
class RedisStandaloneConfigurationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void standaloneProfileCreatesStandaloneConnectionFactory() throws Exception {
        mockMvc.perform(get("/redis/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.configuredMode").value("standalone"))
                .andExpect(jsonPath("$.data.effectiveMode").value("standalone"))
                .andExpect(jsonPath("$.data.host").value("127.0.0.1"))
                .andExpect(jsonPath("$.data.port").value(6379))
                .andExpect(jsonPath("$.data.database").value(0))
                .andExpect(jsonPath("$.data.connectionFactory")
                        .value("org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory"));
    }
}
