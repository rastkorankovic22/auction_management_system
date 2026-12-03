package com.auction.backend.dto;

import java.math.BigDecimal;
import java.util.List;

public record AdminStatsResponse(
        long heldAuctions,
        long soldItems,
        BigDecimal totalRevenue,
        List<OrganizerStatResponse> byOrganizer
) {
}