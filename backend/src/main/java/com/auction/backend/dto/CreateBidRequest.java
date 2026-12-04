package com.auction.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateBidRequest(
        @NotBlank @Size(max = 120) String bidderName,
        @Size(max = 120) String bidderContact,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount
) {
}