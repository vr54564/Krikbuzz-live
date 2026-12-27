package com.krikbuzz.service;

import com.krikbuzz.dto.AuthDtos.*;
import com.krikbuzz.entity.User;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.UserRepository;
import com.krikbuzz.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse signup(SignupRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already registered");
        }
        User user = new User(
                req.email().trim().toLowerCase(),
                passwordEncoder.encode(req.password()),
                req.name().trim(),
                User.Role.FAN
        );
        user = userRepository.save(user);
        String token = jwtService.generateToken(user);
        return new AuthResponse(token, UserDto.from(user));
    }

    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        String token = jwtService.generateToken(user);
        return new AuthResponse(token, UserDto.from(user));
    }
}
