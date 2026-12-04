package com.auction.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateItemRequest(
        @NotNull Integer lotNumber,
        @NotBlank @Size(max = 150) String title,
        String description,
        @NotNull @DecimalMin(value = "0.01") BigDecimal startingPrice,
        @NotNull @DecimalMin(value = "0.01") BigDecimal minIncrement
) {
}