package com.zetwerk.stm.service;

import com.zetwerk.stm.domain.TransferStatus;
import com.zetwerk.stm.domain.UserRole;
import com.zetwerk.stm.domain.Warehouse;
import com.zetwerk.stm.dto.DashboardDtos.DashboardResponse;
import com.zetwerk.stm.dto.DashboardDtos.LowStockItemResponse;
import com.zetwerk.stm.dto.DashboardDtos.WarehouseDashboardResponse;
import com.zetwerk.stm.dto.TransferDtos.TransferSummaryResponse;
import com.zetwerk.stm.dto.WarehouseDtos.StockRowResponse;
import com.zetwerk.stm.security.AuthenticatedUser;
import com.zetwerk.stm.security.CurrentUserService;
import com.zetwerk.stm.repository.ProductRepository;
import com.zetwerk.stm.repository.StockTransferRepository;
import com.zetwerk.stm.repository.WarehouseRepository;
import com.zetwerk.stm.repository.WarehouseStockRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;
    private final WarehouseStockRepository stockRepository;
    private final StockTransferRepository transferRepository;
    private final TransferService transferService;
    private final WarehouseService warehouseService;
    private final CurrentUserService currentUserService;

    public DashboardService(
            WarehouseRepository warehouseRepository,
            ProductRepository productRepository,
            WarehouseStockRepository stockRepository,
            StockTransferRepository transferRepository,
            TransferService transferService,
            WarehouseService warehouseService,
            CurrentUserService currentUserService) {
        this.warehouseRepository = warehouseRepository;
        this.productRepository = productRepository;
        this.stockRepository = stockRepository;
        this.transferRepository = transferRepository;
        this.transferService = transferService;
        this.warehouseService = warehouseService;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(int lowStockThreshold) {
        currentUserService.requireAdmin();
        List<Warehouse> warehouses = warehouseRepository.findAll();
        long activeWarehouses = warehouses.stream().filter(Warehouse::isActive).count();

        Map<String, Long> counts = new LinkedHashMap<>();
        for (TransferStatus status : TransferStatus.values()) {
            counts.put(status.name(), 0L);
        }
        for (Object[] row : transferRepository.countGroupedByStatus()) {
            TransferStatus status = (TransferStatus) row[0];
            Long count = (Long) row[1];
            counts.put(status.name(), count);
        }

        List<LowStockItemResponse> lowStock = stockRepository.findLowStockItems(lowStockThreshold).stream()
                .map(ws -> new LowStockItemResponse(
                        ws.getWarehouse().getId(),
                        ws.getWarehouse().getCode(),
                        ws.getWarehouse().getName(),
                        ws.getProduct().getId(),
                        ws.getProduct().getSku(),
                        ws.getProduct().getName(),
                        ws.getProduct().getUnit(),
                        ws.getQuantity(),
                        ws.getReserved(),
                        ws.getAvailable()))
                .toList();

        List<TransferSummaryResponse> recent = transferService.listTransfers(
                null,
                null,
                null,
                null,
                null,
                null,
                PageRequest.of(0, 6, Sort.by(Sort.Direction.DESC, "createdAt"))).getContent();

        return new DashboardResponse(
                activeWarehouses,
                warehouses.size(),
                productRepository.count(),
                stockRepository.sumTotalQuantity(),
                stockRepository.sumTotalReserved(),
                stockRepository.sumTotalAvailable(),
                counts,
                lowStockThreshold,
                lowStock,
                recent);
    }

    @Transactional(readOnly = true)
    public WarehouseDashboardResponse getWarehouseDashboard(int lowStockThreshold) {
        AuthenticatedUser user = currentUserService.requireUser();
        if (user.role() != UserRole.WAREHOUSE_MANAGER || user.warehouseId() == null) {
            currentUserService.requireAdmin();
            throw new com.zetwerk.stm.exception.ApiException(
                    org.springframework.http.HttpStatus.FORBIDDEN,
                    com.zetwerk.stm.exception.ErrorCode.FORBIDDEN,
                    "This dashboard is only available to warehouse managers");
        }
        Warehouse warehouse = warehouseService.requireWarehouse(user.warehouseId());
        List<StockRowResponse> stock = warehouseService.getWarehouseStock(warehouse.getId());
        List<LowStockItemResponse> lowStock = stock.stream()
                .filter(row -> row.available() <= lowStockThreshold)
                .map(row -> new LowStockItemResponse(
                        warehouse.getId(),
                        warehouse.getCode(),
                        warehouse.getName(),
                        row.productId(),
                        row.sku(),
                        row.productName(),
                        row.unit(),
                        row.quantity(),
                        row.reserved(),
                        row.available()))
                .toList();
        long onHand = stock.stream().mapToLong(StockRowResponse::quantity).sum();
        long reserved = stock.stream().mapToLong(StockRowResponse::reserved).sum();
        var page = PageRequest.of(0, 6, Sort.by(Sort.Direction.DESC, "createdAt"));
        List<TransferSummaryResponse> incoming = transferService.listTransfers(
                null, null, warehouse.getId(), null, null, null, page).getContent();
        List<TransferSummaryResponse> outgoing = transferService.listTransfers(
                null, warehouse.getId(), null, null, null, null, page).getContent();

        return new WarehouseDashboardResponse(
                warehouseService.getWarehouse(warehouse.getId()),
                stock.size(),
                onHand,
                reserved,
                onHand - reserved,
                lowStockThreshold,
                lowStock,
                warehouseService.getWarehouseMovements(warehouse.getId(), page).getContent(),
                incoming,
                outgoing);
    }
}
