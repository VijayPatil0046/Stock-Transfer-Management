package com.zetwerk.stm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class ProductDtos {

    private ProductDtos() {}

    public record CreateProductRequest(
            @NotBlank(message = "SKU is required")
            @Size(min = 2, max = 40, message = "SKU must be between 2 and 40 characters")
            String sku,

            @NotBlank(message = "Product name is required")
            @Size(min = 2, max = 150, message = "Product name must be between 2 and 150 characters")
            String name,

            @Size(max = 20, message = "Unit must be at most 20 characters")
            String unit
    ) {}

    public record UpdateProductRequest(
            @NotBlank(message = "SKU is required")
            @Size(min = 2, max = 40, message = "SKU must be between 2 and 40 characters")
            String sku,

            @NotBlank(message = "Product name is required")
            @Size(min = 2, max = 150, message = "Product name must be between 2 and 150 characters")
            String name,

            @Size(max = 20, message = "Unit must be at most 20 characters")
            String unit
    ) {}

    public record ProductResponse(
            UUID id,
            String sku,
            String name,
            String unit,
            Instant createdAt
    ) {}
}
