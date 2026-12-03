package com.auction.backend.dto;

import com.auction.backend.model.AuctionStatus;

import java.time.LocalDateTime;

public record AuctionSummaryResponse(
        Long id,
        String title,
        String category,
        LocalDateTime startTime,
        LocalDateTime endTime,
        AuctionStatus status,
        Long organizerId,
        String organizerName,
        LocalDateTime createdAt,
        LocalDateTime closedAt
) {
}