package com.stridex.security;

import com.stridex.entity.Athlete;
import com.stridex.repository.AthleteRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final AthleteRepository athleteRepository;

    public CustomUserDetailsService(AthleteRepository athleteRepository) {
        this.athleteRepository = athleteRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Athlete athlete = athleteRepository.findByEmail(email.toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("Athlete not found: " + email));
        return User.withUsername(athlete.getEmail())
                .password(athlete.getPasswordHash())
                .authorities(Collections.emptyList())
                .build();
    }
}
