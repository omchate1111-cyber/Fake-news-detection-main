package com.healthai.health;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:phase7test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "health.jwt.secret=phase7-test-only-key-not-production-12345678901234567890",
        "health.maps.key=", "health.ai.key=", "health.ai.model="
})
@AutoConfigureMockMvc
class Phase7EmergencyTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private String register(String email) throws Exception {
        String password = "ExampleTest123!";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("name", "Synthetic user", "email", email,
                        "password", password, "phone", "0000000000")))).andExpect(status().isCreated());
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + mapper.readTree(body).path("token").asText();
    }

    @Test
    void privateDrillHistoryDoesNotSendOrLeak() throws Exception {
        String owner = register("p7-owner@example.test");
        String other = register("p7-other@example.test");

        mvc.perform(get("/api/emergency/history")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/emergency/sos").header("Authorization", owner)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"purpose\":\"DRILL\",\"latitude\":19.08,\"longitude\":72.88}"))
                .andExpect(status().isBadRequest());

        String body = mvc.perform(post("/api/emergency/sos").header("Authorization", owner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"purpose\":\"DRILL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.purpose").value("DRILL"))
                .andExpect(jsonPath("$.status").value("RECORDED_NOT_SENT"))
                .andExpect(jsonPath("$.latitude").isEmpty())
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(body).path("id").asLong();

        mvc.perform(get("/api/emergency/history").header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get("/api/emergency/history").header("Authorization", other))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(delete("/api/emergency/history/{id}", id).header("Authorization", other))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/emergency/history/{id}", id).header("Authorization", owner))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/emergency/history").header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }
}
