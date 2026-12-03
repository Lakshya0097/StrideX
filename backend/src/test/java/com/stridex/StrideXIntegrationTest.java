package com.stridex;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StrideXIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullAuthUploadAndHistoryFlow() throws Exception {
        // 1. Unauthenticated /me returns 401
        mockMvc.perform(get("/api/v1/athlete/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 2. Register athlete
        String registerBody = """
                {
                  "name": "Lakshya Kumrawat",
                  "email": "lakshya.integration@example.com",
                  "password": "Password123!"
                }
                """;
        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.athlete.email").value("lakshya.integration@example.com"))
                .andReturn();

        JsonNode registerJson = objectMapper.readTree(registerResult.getResponse().getContentAsString());
        String token = registerJson.get("token").asText();
        assertThat(token).isNotBlank();

        // 3. Login returns fresh token
        String loginBody = """
                {
                  "email": "lakshya.integration@example.com",
                  "password": "Password123!"
                }
                """;
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        // 4. /me succeeds with Bearer token
        mockMvc.perform(get("/api/v1/athlete/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Lakshya Kumrawat"));

        // 5. Upload GPX creates activity + Riegel prediction
        String sampleGpx = """
                <?xml version="1.0" encoding="UTF-8"?>
                <gpx version="1.1" xmlns="http://www.topografix.com/GPX/1/1">
                  <trk>
                    <name>Cubbon Park 5K</name>
                    <trkseg>
                      <trkpt lat="12.9716" lon="77.5946"><ele>900</ele><time>2026-06-02T06:00:00Z</time></trkpt>
                      <trkpt lat="12.9941" lon="77.5946"><ele>915</ele><time>2026-06-02T06:12:30Z</time></trkpt>
                      <trkpt lat="13.0166" lon="77.5946"><ele>925</ele><time>2026-06-02T06:25:00Z</time></trkpt>
                    </trkseg>
                  </trk>
                </gpx>
                """;
        MockMultipartFile gpxFile = new MockMultipartFile(
                "file", "cubbon-5k.gpx", "application/gpx+xml", sampleGpx.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/v1/activities/upload")
                        .file(gpxFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Cubbon Park 5K"))
                .andExpect(jsonPath("$.prediction.predicted5kSeconds").isNumber())
                .andExpect(jsonPath("$.prediction.trainingPaceZones.length()").value(5));

        // 6. Malformed GPX returns 400 JSON error
        MockMultipartFile badFile = new MockMultipartFile(
                "file", "bad.gpx", "application/gpx+xml", "not-xml".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/activities/upload")
                        .file(badFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // 7. Paginated history returns uploaded activity
        mockMvc.perform(get("/api/v1/activities?page=0&size=5&sort=activityDate,desc")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Cubbon Park 5K"));
    }
}
