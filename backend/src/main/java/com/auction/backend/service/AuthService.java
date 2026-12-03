package com.auction.backend.service;

import com.auction.backend.dto.LoginRequest;
import com.auction.backend.dto.LoginResponse;
import com.auction.backend.dto.UserResponse;
import com.auction.backend.model.User;
import com.auction.backend.repository.UserRepository;
import com.auction.backend.security.AuthUser;
import com.auction.backend.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        User user = userRepository.findByEmail(request.email()).orElseThrow();
        return new LoginResponse(
                jwtService.generate(user),
                user.getRole().name(),
                user.getFullName(),
                user.getId());
    }

    public UserResponse currentUser(Authentication authentication) {
        User user = ((AuthUser) authentication.getPrincipal()).getUser();
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole().name());
    }
}