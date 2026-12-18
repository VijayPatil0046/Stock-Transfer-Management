package com.zetwerk.stm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class WarehouseDtos {

    private WarehouseDtos() {}

    public record CreateWarehouseRequest(
            @NotBlank(message = "Warehouse code is required")
            @Pattern(regexp = "^[A-Za-z0-9]{2,10}$", message = "Code must be 2-10 alphanumeric characters")
            String code,

            @NotBlank(message = "Warehouse name is required")
            @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
            String name,

            @Size(max = 255, message = "Address must be at most 255 characters")
            String address,

            Boolean active
    ) {}

    public record UpdateWarehouseRequest(
            @NotBlank(message = "Warehouse code is required")
            @Pattern(regexp = "^[A-Za-z0-9]{2,10}$", message = "Code must be 2-10 alphanumeric characters")
            String code,

            @NotBlank(message = "Warehouse name is required")
            @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
            String name,

            @Size(max = 255, message = "Address must be at most 255 characters")
            String address
    ) {}

    public record ToggleActiveRequest(
            @NotNull(message = "Active flag is required")
            Boolean active
    ) {}

    public record WarehouseResponse(
            UUID id,
            String code,
            String name,
            String address,
            boolean active,
            Instant createdAt
    ) {}

    public record StockRowResponse(
            UUID warehouseId,
            UUID productId,
            String sku,
            String productName,
            String unit,
            int quantity,
            int reserved,
            int available,
            Instant updatedAt
    ) {}

    public record StockAdjustmentRequest(
            @NotNull(message = "Product ID is required")
            UUID productId,

            Integer delta,

            Integer newQuantity,

            @NotBlank(message = "Adjustment reason is required")
            @Size(max = 250, message = "Reason must be at most 250 characters")
            String reason
    ) {}

    public record StockMovementResponse(
            UUID id,
            UUID warehouseId,
            String warehouseCode,
            UUID productId,
            String sku,
            String productName,
            String unit,
            String type,
            int quantityChange,
            int quantityBefore,
            int quantityAfter,
            UUID transferId,
            String transferNumber,
            String reason,
            Instant createdAt
    ) {}
}
