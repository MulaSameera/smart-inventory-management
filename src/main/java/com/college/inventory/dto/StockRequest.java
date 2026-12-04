package com.college.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StockRequest(
        @NotNull @Min(value = 1, message = "Stock change must be at least 1") Integer quantity,
        @Size(max = 250) String note
) {}
