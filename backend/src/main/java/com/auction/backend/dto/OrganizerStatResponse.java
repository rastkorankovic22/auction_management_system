package com.auction.backend.dto;

import java.math.BigDecimal;

public record OrganizerStatResponse(
        Long organizerId,
        String organizerName,
        long totalAuctions,
        long closedAuctions,
        long soldItems,
        long unsoldItems,
        BigDecimal revenue
) {
}