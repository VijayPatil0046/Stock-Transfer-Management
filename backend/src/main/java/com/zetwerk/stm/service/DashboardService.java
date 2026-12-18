package com.zetwerk.stm.service;

import com.zetwerk.stm.domain.TransferStatus;
import com.zetwerk.stm.domain.Warehouse;
import com.zetwerk.stm.dto.DashboardDtos.DashboardResponse;
import com.zetwerk.stm.dto.DashboardDtos.LowStockItemResponse;
import com.zetwerk.stm.dto.TransferDtos.TransferSummaryResponse;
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

    public DashboardService(
            WarehouseRepository warehouseRepository,
            ProductRepository productRepository,
            WarehouseStockRepository stockRepository,
            StockTransferRepository transferRepository,
            TransferService transferService) {
        this.warehouseRepository = warehouseRepository;
        this.productRepository = productRepository;
        this.stockRepository = stockRepository;
        this.transferRepository = transferRepository;
        this.transferService = transferService;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(int lowStockThreshold) {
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
                counts,
                lowStockThreshold,
                lowStock,
                recent);
    }
}
