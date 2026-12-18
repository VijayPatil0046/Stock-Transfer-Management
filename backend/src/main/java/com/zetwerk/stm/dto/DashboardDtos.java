package com.zetwerk.stm.dto;

import com.zetwerk.stm.dto.TransferDtos.TransferSummaryResponse;
import com.zetwerk.stm.dto.WarehouseDtos.StockMovementResponse;
import com.zetwerk.stm.dto.WarehouseDtos.WarehouseResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class DashboardDtos {

    private DashboardDtos() {}

    public record LowStockItemResponse(
            UUID warehouseId,
            String warehouseCode,
            String warehouseName,
            UUID productId,
            String sku,
            String productName,
            String unit,
            int quantity,
            int reserved,
            int available
    ) {}

    public record DashboardResponse(
            long activeWarehouses,
            long totalWarehouses,
            long totalProducts,
            long totalUnitsOnHand,
            long totalUnitsReserved,
            long totalUnitsAvailable,
            Map<String, Long> transferCountsByStatus,
            int lowStockThreshold,
            List<LowStockItemResponse> lowStockItems,
            List<TransferSummaryResponse> recentTransfers
    ) {}

    public record WarehouseDashboardResponse(
            WarehouseResponse warehouse,
            long totalProducts,
            long totalUnitsOnHand,
            long totalUnitsReserved,
            long totalUnitsAvailable,
            int lowStockThreshold,
            List<LowStockItemResponse> lowStockItems,
            List<StockMovementResponse> recentMovements,
            List<TransferSummaryResponse> incomingTransfers,
            List<TransferSummaryResponse> outgoingTransfers
    ) {}
}
