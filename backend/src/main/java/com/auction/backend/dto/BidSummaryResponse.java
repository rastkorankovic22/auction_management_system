package com.auction.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BidSummaryResponse(
        Long id,
        String bidderName,
        String bidderContact,
        BigDecimal amount,
        LocalDateTime placedAt
) {
}