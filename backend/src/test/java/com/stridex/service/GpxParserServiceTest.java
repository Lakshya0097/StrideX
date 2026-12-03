package com.stridex.service;

import com.stridex.exception.FileSizeExceededException;
import com.stridex.exception.InvalidGpxException;
import com.stridex.model.GpxMetrics;
import com.stridex.model.ParsedGpx;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class GpxParserServiceTest {

    private final GpxParserService parserService = new GpxParserService(1024 * 1024);
    private final GpxMetricsCalculator metricsCalculator = new GpxMetricsCalculator();

    @Test
    void parsesValidGpxAndComputesMetrics() {
        String gpx = """
                <?xml version="1.0" encoding="UTF-8"?>
                <gpx version="1.1" creator="StrideXTest" xmlns="http://www.topografix.com/GPX/1/1">
                  <trk>
                    <name>Morning Tempo</name>
                    <trkseg>
                      <trkpt lat="12.9716" lon="77.5946"><ele>900.0</ele><time>2026-06-01T06:00:00Z</time></trkpt>
                      <trkpt lat="12.9806" lon="77.5946"><ele>912.5</ele><time>2026-06-01T06:05:00Z</time></trkpt>
                      <trkpt lat="12.9896" lon="77.5946"><ele>908.0</ele><time>2026-06-01T06:10:00Z</time></trkpt>
                    </trkseg>
                  </trk>
                </gpx>
                """;
        MockMultipartFile file = new MockMultipartFile(
                "file", "morning.gpx", "application/gpx+xml", gpx.getBytes(StandardCharsets.UTF_8));

        ParsedGpx parsed = parserService.parse(file);
        GpxMetrics metrics = metricsCalculator.computeMetrics(parsed);

        assertThat(parsed.trackName()).isEqualTo("Morning Tempo");
        assertThat(metrics.trackPointCount()).isEqualTo(3);
        // 0.018 deg lat ~ 2001.5 m
        assertThat(metrics.distanceMeters()).isCloseTo(2001.5, within(10.0));
        assertThat(metrics.durationSeconds()).isEqualTo(600L);
        assertThat(metrics.elevationGainMeters()).isCloseTo(12.5, within(0.01));
    }

    @Test
    void rejectsMalformedXml() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "broken.gpx", "application/gpx+xml", "<gpx><trkpt".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> parserService.parse(file))
                .isInstanceOf(InvalidGpxException.class);
    }

    @Test
    void rejectsOversizedFile() {
        GpxParserService tinyLimitParser = new GpxParserService(10);
        MockMultipartFile file = new MockMultipartFile(
                "file", "big.gpx", "application/gpx+xml", "<gpx>123456789012345</gpx>".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> tinyLimitParser.parse(file))
                .isInstanceOf(FileSizeExceededException.class);
    }

    @Test
    void rejectsWrongExtensionOrTooFewTrackpoints() {
        MockMultipartFile txtFile = new MockMultipartFile(
                "file", "run.txt", "text/plain", "<gpx/>".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> parserService.parse(txtFile))
                .isInstanceOf(InvalidGpxException.class);

        String singlePointGpx = """
                <gpx version="1.1">
                  <trk><trkseg>
                    <trkpt lat="12.9716" lon="77.5946"><time>2026-06-01T06:00:00Z</time></trkpt>
                  </trkseg></trk>
                </gpx>
                """;
        MockMultipartFile singlePoint = new MockMultipartFile(
                "file", "single.gpx", "application/gpx+xml", singlePointGpx.getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> parserService.parse(singlePoint))
                .isInstanceOf(InvalidGpxException.class);
    }
}
