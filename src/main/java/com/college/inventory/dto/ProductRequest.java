package com.college.inventory.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank(message = "Product name is required")
        @Size(max = 120) String name,
        @NotBlank(message = "Category is required")
        @Size(max = 80) String category,
        @NotNull @DecimalMin(value = "0.01", message = "Price must be greater than zero")
        BigDecimal price,
        @Min(value = 0, message = "Quantity cannot be negative") int quantity,
        @Min(value = 0, message = "Low-stock threshold cannot be negative") int lowStockThreshold
) {}
