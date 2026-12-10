package com.stridex.controller;

import com.stridex.dto.AthleteResponse;
import com.stridex.dto.HistoricalPredictionResponse;
import com.stridex.dto.PerformanceTrendPointResponse;
import com.stridex.service.AuthService;
import com.stridex.service.PerformanceProfileService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/athlete")
public class AthleteController {

    private final AuthService authService;
    private final PerformanceProfileService performanceProfileService;

    public AthleteController(AuthService authService, PerformanceProfileService performanceProfileService) {
        this.authService = authService;
        this.performanceProfileService = performanceProfileService;
    }

    @GetMapping("/me")
    public ResponseEntity<AthleteResponse> me(Authentication authentication) {
        return ResponseEntity.ok(authService.getAthleteProfile(authentication.getName()));
    }

    @GetMapping("/me/predictions")
    public ResponseEntity<HistoricalPredictionResponse> historicalPredictions(Authentication authentication) {
        return ResponseEntity.ok(performanceProfileService.getHistoricalPredictions(authentication.getName()));
    }

    @GetMapping("/me/trend")
    public ResponseEntity<List<PerformanceTrendPointResponse>> performanceTrend(Authentication authentication) {
        return ResponseEntity.ok(performanceProfileService.getPerformanceTrend(authentication.getName()));
    }
}
