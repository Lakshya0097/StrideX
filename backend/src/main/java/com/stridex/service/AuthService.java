package com.stridex.service;

import com.stridex.dto.AthleteResponse;
import com.stridex.dto.AuthResponse;
import com.stridex.dto.LoginRequest;
import com.stridex.dto.RegisterRequest;
import com.stridex.entity.Athlete;
import com.stridex.exception.DuplicateEmailException;
import com.stridex.exception.ResourceNotFoundException;
import com.stridex.repository.AthleteRepository;
import com.stridex.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AthleteRepository athleteRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            AthleteRepository athleteRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authenticationManager) {
        this.athleteRepository = athleteRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (athleteRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateEmailException("An account with this email already exists");
        }

        Athlete athlete = new Athlete(
                request.name().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.password())
        );
        Athlete saved = athleteRepository.save(athlete);
        log.info("Registered athlete id={} email={}", saved.getId(), saved.getEmail());

        String token = jwtService.generateToken(saved.getEmail());
        return new AuthResponse(token, jwtService.getExpirationMs(), toAthleteResponse(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        Athlete athlete = athleteRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Athlete not found"));

        log.info("Athlete logged in id={}", athlete.getId());
        String token = jwtService.generateToken(athlete.getEmail());
        return new AuthResponse(token, jwtService.getExpirationMs(), toAthleteResponse(athlete));
    }

    @Transactional(readOnly = true)
    public AthleteResponse getAthleteProfile(String email) {
        Athlete athlete = athleteRepository.findByEmail(email.toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Athlete not found"));
        return toAthleteResponse(athlete);
    }

    private AthleteResponse toAthleteResponse(Athlete athlete) {
        return new AthleteResponse(
                athlete.getId(),
                athlete.getName(),
                athlete.getEmail(),
                athlete.getCreatedAt()
        );
    }
}
