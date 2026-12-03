package com.auction.backend.dto;

import com.auction.backend.model.AuctionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record AuctionDetailResponse(
        Long id,
        String title,
        String description,
        String category,
        LocalDateTime startTime,
        LocalDateTime endTime,
        AuctionStatus status,
        Long organizerId,
        String organizerName,
        LocalDateTime createdAt,
        LocalDateTime closedAt,
        BigDecimal totalRevenue,
        List<AuctionItemDetailResponse> items
) {
}