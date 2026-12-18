package com.healthai.health;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthai.health.entity.DoctorProfile;
import com.healthai.health.repository.DoctorProfileRepository;
import com.healthai.health.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:phase6test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "health.jwt.secret=phase6-test-key-not-for-production-12345678901234567890",
        "health.maps.key=", "health.ai.key=", "health.ai.model="
})
@AutoConfigureMockMvc
class Phase6AppointmentTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository users;
    @Autowired DoctorProfileRepository doctors;

    private String register(String email, String name) throws Exception {
        String password = "ExampleTest123!";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("name", name, "email", email,
                                "password", password, "phone", "0000000000"))))
                .andExpect(status().isCreated());
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + mapper.readTree(body).path("token").asText();
    }

    private Long provision(String email) {
        DoctorProfile d = new DoctorProfile();
        d.account = users.findByEmail(email).orElseThrow();
        d.displayName = "Test provider";
        d.specialization = "General Medicine";
        d.hospital = "Local test clinic";
        d.testAccount = true;
        return doctors.saveAndFlush(d).id;
    }

    @Test
    void providerWorkflowAndAuthorization() throws Exception {
        String patient = register("p6-patient@example.test", "Patient test");
        String stranger = register("p6-other@example.test", "Other patient");
        String provider = register("p6-provider@example.test", "Provider account");
        String otherProvider = register("p6-other-provider@example.test", "Other provider");
        Long doctor = provision("p6-provider@example.test");
        provision("p6-other-provider@example.test");

        mvc.perform(get("/api/provider/me").header("Authorization", patient))
                .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(false));
        mvc.perform(get("/api/provider/appointments").header("Authorization", patient))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/doctors").header("Authorization", patient))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].demo").value(true));
        LocalDateTime time = LocalDateTime.now(ZoneId.of("Asia/Kolkata")).plusDays(1)
                .withHour(10).withMinute(0).withSecond(0).withNano(0);
        String payload = mapper.writeValueAsString(Map.of("doctorId", doctor,
                "scheduledAt", time, "reason", "Synthetic test visit"));

        String result = mvc.perform(post("/api/appointments").header("Authorization", patient)
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(result).path("id").asLong();
        mvc.perform(post("/api/appointments").header("Authorization", stranger)
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isConflict());
        mvc.perform(patch("/api/provider/appointments/{id}/confirm", id).header("Authorization", stranger))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/provider/appointments/{id}/confirm", id).header("Authorization", otherProvider))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/provider/appointments").header("Authorization", otherProvider))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/provider/appointments").header("Authorization", provider))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].patientName").value("Patient test"));
        mvc.perform(patch("/api/provider/appointments/{id}/confirm", id).header("Authorization", provider))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
        mvc.perform(patch("/api/appointments/{id}/cancel", id).header("Authorization", stranger))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/appointments/{id}", id).header("Authorization", patient)
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING"));
        mvc.perform(patch("/api/provider/appointments/{id}/decline", id).header("Authorization", provider))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DECLINED"));
        mvc.perform(post("/api/appointments").header("Authorization", stranger)
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated());
    }
}
