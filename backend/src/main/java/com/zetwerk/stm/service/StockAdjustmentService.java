package com.zetwerk.stm.service;

import com.zetwerk.stm.domain.MovementType;
import com.zetwerk.stm.domain.Product;
import com.zetwerk.stm.domain.StockMovement;
import com.zetwerk.stm.domain.Warehouse;
import com.zetwerk.stm.domain.WarehouseStock;
import com.zetwerk.stm.dto.WarehouseDtos.StockAdjustmentRequest;
import com.zetwerk.stm.dto.WarehouseDtos.StockRowResponse;
import com.zetwerk.stm.exception.ApiException;
import com.zetwerk.stm.exception.ErrorCode;
import com.zetwerk.stm.repository.StockMovementRepository;
import com.zetwerk.stm.repository.WarehouseStockRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StockAdjustmentService {

    private final WarehouseService warehouseService;
    private final ProductService productService;
    private final WarehouseStockRepository stockRepository;
    private final StockMovementRepository movementRepository;

    public StockAdjustmentService(
            WarehouseService warehouseService,
            ProductService productService,
            WarehouseStockRepository stockRepository,
            StockMovementRepository movementRepository) {
        this.warehouseService = warehouseService;
        this.productService = productService;
        this.stockRepository = stockRepository;
        this.movementRepository = movementRepository;
    }

    @Transactional
    public StockRowResponse adjustStock(UUID warehouseId, StockAdjustmentRequest req) {
        if ((req.delta() == null && req.newQuantity() == null)
                || (req.delta() != null && req.newQuantity() != null)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATION_ERROR,
                    "Specify exactly one of delta or newQuantity");
        }

        Warehouse warehouse = warehouseService.requireWarehouse(warehouseId);
        Product product = productService.requireProduct(req.productId());

        stockRepository.ensureStockRowExists(warehouseId, product.getId());
        WarehouseStock stock = stockRepository.findByIdForUpdate(warehouseId, product.getId())
                .orElseThrow(() -> new IllegalStateException("Stock row missing after upsert"));

        int before = stock.getQuantity();
        int target = req.newQuantity() != null ? req.newQuantity() : before + req.delta();

        if (target < 0 || target < stock.getReserved()) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    ErrorCode.STOCK_BELOW_RESERVED,
                    String.format(
                            "Resulting quantity (%d) cannot be negative or below reserved units (%d)",
                            target, stock.getReserved()));
        }

        int change = target - before;
        stock.setQuantity(target);
        stockRepository.saveAndFlush(stock);

        String reason = (req.reason() == null || req.reason().isBlank())
                ? "Manual stock adjustment"
                : req.reason().trim();

        movementRepository.save(new StockMovement(
                warehouse,
                product,
                MovementType.ADJUSTMENT,
                change,
                before,
                target,
                null,
                reason));

        return new StockRowResponse(
                warehouse.getId(),
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getUnit(),
                stock.getQuantity(),
                stock.getReserved(),
                stock.getAvailable(),
                stock.getUpdatedAt());
    }
}
