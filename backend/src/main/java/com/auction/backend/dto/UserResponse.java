package com.auction.backend.dto;

public record UserResponse(
        Long userId,
        String fullName,
        String email,
        String role
) {
}