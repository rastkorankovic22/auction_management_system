package com.auction.backend.dto;

import java.math.BigDecimal;
import java.util.List;

public record AdminStatsResponse(
        long heldAuctions,
        long soldItems,
        long unsoldItems,
        BigDecimal totalRevenue,
        List<OrganizerStatResponse> byOrganizer
) {
}