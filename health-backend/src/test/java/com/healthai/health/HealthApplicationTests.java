package com.healthai.health;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import java.util.Map;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={
 "spring.datasource.url=jdbc:h2:mem:healthtest;MODE=MySQL;DB_CLOSE_DELAY=-1",
 "spring.datasource.username=sa","spring.datasource.password=",
 "spring.jpa.hibernate.ddl-auto=create-drop",
 "health.jwt.secret=integration-test-only-key-not-for-production-123456789",
 "health.maps.key=","health.ai.key=","health.ai.model="
})
@AutoConfigureMockMvc
class HealthApplicationTests {
 @Autowired MockMvc mvc;
 @Autowired ObjectMapper mapper;
 private String createUser(String email)throws Exception {
  mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
   .content(mapper.writeValueAsString(Map.of("name","Test User","email",email,"password","ExampleTest123!","phone","1234567890")))).andExpect(status().isCreated());
  String body=mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
   .content(mapper.writeValueAsString(Map.of("email",email,"password","ExampleTest123!")))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
  return "Bearer "+mapper.readTree(body).path("token").asText();
 }
 @Test void authenticationAndOwnership()throws Exception {
  mvc.perform(get("/api/profile")).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/profile").header("Authorization","Bearer invalid")).andExpect(status().isUnauthorized());
  String a=createUser("alice@example.test"), b=createUser("bob@example.test");
  mvc.perform(put("/api/profile").header("Authorization",a).contentType(MediaType.APPLICATION_JSON).content("{\"age\":30}")).andExpect(status().isOk()).andExpect(jsonPath("$.age").value(30));
  mvc.perform(get("/api/profile").header("Authorization",a)).andExpect(jsonPath("$.email").value("alice@example.test"));
  var upload=new MockMultipartFile("file","test.pdf","application/pdf","%PDF-1.4\nexample".getBytes());
  String record=mvc.perform(multipart("/api/medical-records").file(upload).param("title","Test").param("category","LAB").header("Authorization",a)).andExpect(status().isCreated()).andExpect(jsonPath("$.content").doesNotExist()).andReturn().getResponse().getContentAsString();
  long id=mapper.readTree(record).path("id").asLong();
  mvc.perform(get("/api/medical-records/"+id+"/download").header("Authorization",a)).andExpect(status().isOk());
  mvc.perform(get("/api/medical-records/"+id+"/download").header("Authorization",b)).andExpect(status().isNotFound());
  mvc.perform(delete("/api/medical-records/"+id).header("Authorization",b)).andExpect(status().isNotFound());
  mvc.perform(get("/api/dashboard").header("Authorization",a)).andExpect(jsonPath("$.medicalRecords").value(1));
  mvc.perform(get("/api/dashboard").header("Authorization",b)).andExpect(jsonPath("$.medicalRecords").value(0));
  mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"alice@example.test\",\"password\":\"bad\"}")).andExpect(status().isUnauthorized());
 }
}
