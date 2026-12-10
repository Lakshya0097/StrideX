package com.stridex.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String VALID_SECRET =
            "StrideXUnitTestSecretKeyMustBeAtLeast32BytesLongForHS256!";

    @Test
    void failsFastWhenSecretIsMissingOrTooShort() {
        assertThatThrownBy(() -> new JwtService(null, 60_000L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");

        assertThatThrownBy(() -> new JwtService("   ", 60_000L))
                .isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> new JwtService("short-secret-under-32-bytes", 60_000L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }

    @Test
    void generatesAndValidatesToken() {
        JwtService jwtService = new JwtService(VALID_SECRET, 60_000L);
        String token = jwtService.generateToken("runner@example.com");
        UserDetails user = new User("runner@example.com", "hashed", List.of());

        assertThat(jwtService.extractEmail(token)).isEqualTo("runner@example.com");
        assertThat(jwtService.isTokenValid(token, user)).isTrue();
    }

    @Test
    void rejectsExpiredAndTamperedTokens() {
        JwtService expiredJwtService = new JwtService(VALID_SECRET, -1_000L);
        String expiredToken = expiredJwtService.generateToken("runner@example.com");

        JwtService validator = new JwtService(VALID_SECRET, 60_000L);
        assertThatThrownBy(() -> validator.extractEmail(expiredToken))
                .isInstanceOf(ExpiredJwtException.class);

        String validToken = validator.generateToken("runner@example.com");
        String tamperedToken = validToken.substring(0, validToken.length() - 4) + "abcd";
        assertThatThrownBy(() -> validator.extractEmail(tamperedToken))
                .isInstanceOf(JwtException.class);
    }
}
