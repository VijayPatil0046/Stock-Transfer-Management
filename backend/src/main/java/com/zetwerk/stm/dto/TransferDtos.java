package com.zetwerk.stm.dto;

import com.zetwerk.stm.domain.TransferAction;
import com.zetwerk.stm.domain.TransferStatus;
import com.zetwerk.stm.dto.WarehouseDtos.StockMovementResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class TransferDtos {

    private TransferDtos() {}

    public record TransferLineRequest(
            @NotNull(message = "Product ID is required")
            UUID productId,

            @Min(value = 1, message = "Quantity must be at least 1")
            int quantity
    ) {}

    public record CreateTransferRequest(
            @NotNull(message = "Source warehouse ID is required")
            UUID sourceWarehouseId,

            @NotNull(message = "Destination warehouse ID is required")
            UUID destinationWarehouseId,

            @NotEmpty(message = "At least one transfer line is required")
            @Size(min = 1, max = 20, message = "A transfer can have between 1 and 20 line items")
            @Valid
            List<TransferLineRequest> lines,

            @Size(max = 250, message = "Notes must be at most 250 characters")
            String notes,

            @Size(max = 100, message = "Requested by must be at most 100 characters")
            String requestedBy
    ) {}

    public record TransitionRequest(
            @Size(max = 250, message = "Comment must be at most 250 characters")
            String comment
    ) {}

    public record WarehouseSummary(
            UUID id,
            String code,
            String name,
            boolean active
    ) {}

    public record TransferLineResponse(
            UUID id,
            UUID productId,
            String sku,
            String productName,
            String unit,
            int quantity
    ) {}

    public record StatusHistoryResponse(
            UUID id,
            TransferStatus fromStatus,
            TransferStatus toStatus,
            String comment,
            Instant changedAt
    ) {}

    public record TransferSummaryResponse(
            UUID id,
            String transferNumber,
            WarehouseSummary sourceWarehouse,
            WarehouseSummary destinationWarehouse,
            TransferStatus status,
            int lineCount,
            int totalUnits,
            String notes,
            String requestedBy,
            Instant createdAt,
            Instant updatedAt,
            Instant completedAt
    ) {}

    public record TransferDetailResponse(
            UUID id,
            String transferNumber,
            WarehouseSummary sourceWarehouse,
            WarehouseSummary destinationWarehouse,
            TransferStatus status,
            String notes,
            String requestedBy,
            long version,
            Instant createdAt,
            Instant updatedAt,
            Instant completedAt,
            List<TransferLineResponse> lines,
            List<StatusHistoryResponse> history,
            List<StockMovementResponse> movements,
            List<TransferAction> allowedActions
    ) {}
}
