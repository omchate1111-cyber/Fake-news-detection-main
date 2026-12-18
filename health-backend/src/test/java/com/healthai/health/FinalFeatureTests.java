package com.healthai.health;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.time.*;
import java.util.Map;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:finalfeatures;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "health.jwt.secret=final-test-only-key-not-production-12345678901234567890",
        "health.zone=Asia/Kolkata"
})
@AutoConfigureMockMvc
class FinalFeatureTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    private String user(String email) throws Exception {
        String password = "ExampleTest123!";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("name","Synthetic user","email",email,
                        "phone","0000000000","password",password)))).andExpect(status().isCreated());
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("email",email,"password",password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + mapper.readTree(body).path("token").asText();
    }
    @Test void measuredDataAndOwnership() throws Exception {
        String a = user("metric-owner@example.test"), b = user("metric-other@example.test");
        String measured = Instant.now().minusSeconds(60).toString();
        String body = mvc.perform(post("/api/wearables/metrics").header("Authorization",a)
                .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(Map.of(
                        "metricType","HEART_RATE","metricValue",72,"measuredAt",measured,"source","BROWSER_BLE",
                        "deviceName","Synthetic sensor")))).andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("BROWSER_BLE_REPORTED"))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(body).path("id").asLong();
        mvc.perform(post("/api/wearables/metrics").header("Authorization",a)
                .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(Map.of(
                        "metricType","STEPS","metricValue",72,"measuredAt",measured,"source","BROWSER_BLE"))))
                .andExpect(status().isBadRequest());
        String from = Instant.now().minusSeconds(86400).toString(), to = Instant.now().toString();
        mvc.perform(get("/api/analytics").header("Authorization",a).param("from",from).param("to",to))
                .andExpect(status().isOk()).andExpect(jsonPath("$.measurements.length()").value(1))
                .andExpect(jsonPath("$.measurements[0].id").value(id));
        mvc.perform(get("/api/analytics").header("Authorization",b).param("from",from).param("to",to))
                .andExpect(status().isOk()).andExpect(jsonPath("$.measurements.length()").value(0));
        mvc.perform(delete("/api/wearables/metrics/{id}",id).header("Authorization",b)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/wearables/metrics/{id}",id).header("Authorization",a)).andExpect(status().isNoContent());
    }
    @Test void reminderReportsAndStaticApp() throws Exception {
        mvc.perform(get("/api/status")).andExpect(status().isOk());
        mvc.perform(get("/index.html")).andExpect(status().isOk());
        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
        String a = user("reminder-owner@example.test"), b = user("reminder-other@example.test");
        LocalDate day = LocalDate.now(ZoneId.of("Asia/Kolkata")).minusDays(1);
        String body = mvc.perform(post("/api/medicine-reminders").header("Authorization",a)
                .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(Map.of(
                        "name","Synthetic reminder","dosage","Fixture","startDate",day.toString(),
                        "endDate",day.toString(),"scheduledTime","08:00","active",true))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(body).path("id").asLong();
        mvc.perform(post("/api/medicine-reminders/{id}/taken",id).param("date",day.toString())
                .header("Authorization",b)).andExpect(status().isNotFound());
        mvc.perform(post("/api/medicine-reminders/{id}/missed",id).param("date",day.toString())
                .header("Authorization",a)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("MISSED"));
        mvc.perform(post("/api/medicine-reminders/{id}/taken",id).param("date",day.toString())
                .header("Authorization",a)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("TAKEN"));
        mvc.perform(post("/api/medicine-reminders/{id}/missed",id).param("date",day.plusDays(5).toString())
                .header("Authorization",a)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/medicine-reminders/history").header("Authorization",a))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }
}
