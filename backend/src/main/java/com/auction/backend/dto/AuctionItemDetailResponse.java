package com.auction.backend.dto;

import com.auction.backend.model.ItemStatus;

import java.math.BigDecimal;
import java.util.List;

public record AuctionItemDetailResponse(
        Long id,
        Integer lotNumber,
        String title,
        String description,
        BigDecimal startingPrice,
        BigDecimal minIncrement,
        BigDecimal currentPrice,
        String winnerName,
        ItemStatus status,
        List<BidSummaryResponse> bids
) {
}