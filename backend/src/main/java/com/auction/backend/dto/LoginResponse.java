package com.auction.backend.dto;

public record LoginResponse(
        String token,
        String role,
        String fullName,
        Long userId
) {
}