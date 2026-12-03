package com.auction.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record UpdateAuctionRequest(
        @NotBlank @Size(max = 150) String title,
        String description,
        @NotBlank @Size(max = 80) String category,
        @NotNull LocalDateTime startTime,
        @NotNull LocalDateTime endTime,
        @NotNull Long organizerId
) {
}