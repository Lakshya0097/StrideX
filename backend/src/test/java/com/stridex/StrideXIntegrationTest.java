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
                .andExpect(jsonPath("$.routePoints.length()").value(3))
                .andExpect(jsonPath("$.routePoints[0].cumulativeDistanceMeters").value(0.0))
                .andExpect(jsonPath("$.prediction.basisLabel").value("this run"))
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

    @Test
    void historicalPredictionsAndTrendPickBestActivityAndEnforceIsolation() throws Exception {
        // Unauthenticated calls return 401
        mockMvc.perform(get("/api/v1/athlete/me/predictions"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/athlete/me/trend"))
                .andExpect(status().isUnauthorized());

        String tokenA = registerAndGetToken("Runner A", "runner.a@example.com");
        String tokenB = registerAndGetToken("Runner B", "runner.b@example.com");

        // Athlete with zero runs gets 404 on predictions and empty trend
        mockMvc.perform(get("/api/v1/athlete/me/predictions")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mockMvc.perform(get("/api/v1/athlete/me/trend")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Upload slower run first (5 km in 30:00)
        long slowRunId = uploadSampleGpx(tokenA, "Slow 5K", "2026-06-01T06:00:00Z", "2026-06-01T06:30:00Z");
        // Upload faster run second (5 km in 20:00)
        long fastRunId = uploadSampleGpx(tokenA, "Fast 5K", "2026-06-05T06:00:00Z", "2026-06-05T06:20:00Z");

        assertThat(fastRunId).isNotEqualTo(slowRunId);

        mockMvc.perform(get("/api/v1/athlete/me/predictions")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.basisLabel").value("based on your history"))
                .andExpect(jsonPath("$.basisActivityId").value(fastRunId))
                .andExpect(jsonPath("$.basisActivityTitle").value("Fast 5K"))
                .andExpect(jsonPath("$.activitiesConsidered").value(2))
                .andExpect(jsonPath("$.predicted5kSeconds").value(1199))
                .andExpect(jsonPath("$.trainingPaceZones.length()").value(5));

        mockMvc.perform(get("/api/v1/athlete/me/trend")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].activityId").value(slowRunId))
                .andExpect(jsonPath("$[1].activityId").value(fastRunId));

        // Athlete B cannot see Athlete A's history
        mockMvc.perform(get("/api/v1/athlete/me/predictions")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/athlete/me/trend")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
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

    private long uploadSampleGpx(String token, String title, String startIso, String endIso) throws Exception {
        String gpx = """
                <?xml version="1.0" encoding="UTF-8"?>
                <gpx version="1.1" xmlns="http://www.topografix.com/GPX/1/1">
                  <trk>
                    <name>%s</name>
                    <trkseg>
                      <trkpt lat="12.9716" lon="77.5946"><ele>900</ele><time>%s</time></trkpt>
                      <trkpt lat="13.0166" lon="77.5946"><ele>910</ele><time>%s</time></trkpt>
                    </trkseg>
                  </trk>
                </gpx>
                """.formatted(title, startIso, endIso);
        MockMultipartFile file = new MockMultipartFile(
                "file", "run.gpx", "application/gpx+xml", gpx.getBytes(StandardCharsets.UTF_8));
        MvcResult result = mockMvc.perform(multipart("/api/v1/activities/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
