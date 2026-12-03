package com.stridex.controller;

import com.stridex.dto.AthleteResponse;
import com.stridex.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/athlete")
public class AthleteController {

    private final AuthService authService;

    public AthleteController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    public ResponseEntity<AthleteResponse> me(Authentication authentication) {
        return ResponseEntity.ok(authService.getAthleteProfile(authentication.getName()));
    }
}
