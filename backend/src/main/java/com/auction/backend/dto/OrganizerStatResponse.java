package com.auction.backend.dto;

import java.math.BigDecimal;

public record OrganizerStatResponse(
        Long organizerId,
        String organizerName,
        long totalAuctions,
        long soldItems,
        BigDecimal revenue
) {
}