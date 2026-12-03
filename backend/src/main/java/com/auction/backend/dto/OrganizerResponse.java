package com.auction.backend.dto;

public record OrganizerResponse(
        Long id,
        String fullName,
        String email,
        boolean active,
        long activeAuctions,
        long finishedAuctions
) {
}
