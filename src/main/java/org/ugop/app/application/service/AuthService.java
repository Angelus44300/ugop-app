package org.ugop.app.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ugop.app.api.dto.AuthResponse;
import org.ugop.app.api.dto.LoginRequest;
import org.ugop.app.api.dto.RegisterRequest;
import org.ugop.app.infrastructure.persistence.UserEntity;
import org.ugop.app.infrastructure.persistence.UserRepository;
import org.ugop.app.infrastructure.security.JwtService;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Un compte existe déjà avec cet email.");
        }

        var user = UserEntity.builder()
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .firstName(request.firstName())
                .lastName(request.lastName())
                .role("USER")
                .build();

        userRepository.save(user);

        var jwtToken = jwtService.generateToken(user.getEmail());
        return new AuthResponse(jwtToken, user.getEmail(), user.getFirstName(), user.getLastName(), user.getRole());
    }

    public AuthResponse login(LoginRequest request) {
        var user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new IllegalArgumentException("Identifiants invalides."));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new IllegalArgumentException("Identifiants invalides.");
        }

        var jwtToken = jwtService.generateToken(user.getEmail());
        return new AuthResponse(jwtToken, user.getEmail(), user.getFirstName(), user.getLastName(), user.getRole());
    }
}