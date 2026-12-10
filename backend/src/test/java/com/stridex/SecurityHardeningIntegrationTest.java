package com.stridex;

import com.stridex.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityHardeningIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${app.jwt.secret}")
    private String testJwtSecret;

    @Test
    void rejectsWeakRegistrationAndDuplicateEmailAndWrongPassword() throws Exception {
        String weakRegister = """
                {
                  "name": "Test User",
                  "email": "not-an-email",
                  "password": "weak"
                }
                """;
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(weakRegister))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.password").isNotEmpty());

        String validRegister = """
                {
                  "name": "Secure Runner",
                  "email": "secure.runner@example.com",
                  "password": "Password123!"
                }
                """;
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegister))
                .andExpect(status().isCreated());

        // Duplicate email returns 409 Conflict
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegister))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Wrong password returns 401 Unauthorized
        String wrongLogin = """
                {
                  "email": "secure.runner@example.com",
                  "password": "WrongPassword1!"
                }
                """;
        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "203.0.113.10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongLogin))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void rejectsExpiredAndTamperedTokensAndEnforcesActivityIsolation() throws Exception {
        JwtService expiredJwtService = new JwtService(testJwtSecret, -1_000L);
        String expiredToken = expiredJwtService.generateToken("secure.runner@example.com");

        mockMvc.perform(get("/api/v1/athlete/me")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        String tokenOwner = registerAndGetToken("Owner", "owner.iso@example.com");
        String tokenOther = registerAndGetToken("Other", "other.iso@example.com");

        String tampered = tokenOwner.substring(0, tokenOwner.length() - 4) + "zzzz";
        mockMvc.perform(get("/api/v1/athlete/me")
                        .header("Authorization", "Bearer " + tampered))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        long ownersActivityId = uploadRun(tokenOwner);

        // Another athlete must get 404 (never the activity data) on GET and DELETE
        mockMvc.perform(get("/api/v1/activities/{id}", ownersActivityId)
                        .header("Authorization", "Bearer " + tokenOther))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(delete("/api/v1/activities/{id}", ownersActivityId)
                        .header("Authorization", "Bearer " + tokenOther))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void rateLimitsExcessiveLoginAttemptsPerIp() throws Exception {
        registerAndGetToken("Rate User", "ratelimit@example.com");
        String badLogin = """
                {
                  "email": "ratelimit@example.com",
                  "password": "WrongPassword1!"
                }
                """;

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .header("X-Forwarded-For", "203.0.113.99")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(badLogin))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "203.0.113.99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badLogin))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));
    }

    private String registerAndGetToken(String name, String email) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "password": "Password123!"
                }
                """.formatted(name, email);
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private long uploadRun(String token) throws Exception {
        String gpx = """
                <?xml version="1.0" encoding="UTF-8"?>
                <gpx version="1.1" xmlns="http://www.topografix.com/GPX/1/1">
                  <trk>
                    <name>Owner Run</name>
                    <trkseg>
                      <trkpt lat="12.9716" lon="77.5946"><ele>900</ele><time>2026-06-02T06:00:00Z</time></trkpt>
                      <trkpt lat="13.0166" lon="77.5946"><ele>910</ele><time>2026-06-02T06:25:00Z</time></trkpt>
                    </trkseg>
                  </trk>
                </gpx>
                """;
        MockMultipartFile file = new MockMultipartFile(
                "file", "owner.gpx", "application/gpx+xml", gpx.getBytes(StandardCharsets.UTF_8));
        MvcResult result = mockMvc.perform(multipart("/api/v1/activities/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
