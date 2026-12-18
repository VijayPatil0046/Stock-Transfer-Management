package com.zetwerk.stm.service;

import com.zetwerk.stm.domain.TransferStatus;
import com.zetwerk.stm.domain.Warehouse;
import com.zetwerk.stm.dto.WarehouseDtos.CreateWarehouseRequest;
import com.zetwerk.stm.dto.WarehouseDtos.StockMovementResponse;
import com.zetwerk.stm.dto.WarehouseDtos.StockRowResponse;
import com.zetwerk.stm.dto.WarehouseDtos.UpdateWarehouseRequest;
import com.zetwerk.stm.dto.WarehouseDtos.WarehouseResponse;
import com.zetwerk.stm.exception.ApiException;
import com.zetwerk.stm.exception.ErrorCode;
import com.zetwerk.stm.repository.StockMovementRepository;
import com.zetwerk.stm.repository.StockTransferRepository;
import com.zetwerk.stm.repository.WarehouseRepository;
import com.zetwerk.stm.repository.WarehouseStockRepository;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WarehouseService {

    private static final EnumSet<TransferStatus> ACTIVE_TRANSFER_STATUSES =
            EnumSet.of(TransferStatus.PENDING, TransferStatus.APPROVED, TransferStatus.IN_TRANSIT);

    private final WarehouseRepository warehouseRepository;
    private final WarehouseStockRepository warehouseStockRepository;
    private final StockTransferRepository transferRepository;
    private final StockMovementRepository movementRepository;

    public WarehouseService(
            WarehouseRepository warehouseRepository,
            WarehouseStockRepository warehouseStockRepository,
            StockTransferRepository transferRepository,
            StockMovementRepository movementRepository) {
        this.warehouseRepository = warehouseRepository;
        this.warehouseStockRepository = warehouseStockRepository;
        this.transferRepository = transferRepository;
        this.movementRepository = movementRepository;
    }

    @Transactional(readOnly = true)
    public List<WarehouseResponse> listWarehouses(Boolean active) {
        List<Warehouse> list = active == null
                ? warehouseRepository.findAllByOrderByCodeAsc()
                : warehouseRepository.findByActiveOrderByCodeAsc(active);
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public WarehouseResponse getWarehouse(UUID id) {
        return toResponse(requireWarehouse(id));
    }

    @Transactional
    public WarehouseResponse createWarehouse(CreateWarehouseRequest req) {
        String code = normalizeCode(req.code());
        String name = req.name().trim();
        String address = req.address() != null ? req.address().trim() : null;

        if (warehouseRepository.existsByCodeIgnoreCase(code)) {
            throw new ApiException(HttpStatus.CONFLICT, ErrorCode.DUPLICATE_CODE, "Warehouse code already exists: " + code);
        }
        if (warehouseRepository.existsByNameIgnoreCase(name)) {
            throw new ApiException(HttpStatus.CONFLICT, ErrorCode.DUPLICATE_CODE, "Warehouse name already exists: " + name);
        }

        Warehouse warehouse = new Warehouse();
        warehouse.setCode(code);
        warehouse.setName(name);
        warehouse.setAddress(address);
        warehouse.setActive(req.active() == null || req.active());

        return toResponse(warehouseRepository.save(warehouse));
    }

    @Transactional
    public WarehouseResponse updateWarehouse(UUID id, UpdateWarehouseRequest req) {
        Warehouse warehouse = requireWarehouse(id);
        String code = normalizeCode(req.code());
        String name = req.name().trim();
        String address = req.address() != null ? req.address().trim() : null;

        if (warehouseRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ApiException(HttpStatus.CONFLICT, ErrorCode.DUPLICATE_CODE, "Warehouse code already exists: " + code);
        }
        if (warehouseRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ApiException(HttpStatus.CONFLICT, ErrorCode.DUPLICATE_CODE, "Warehouse name already exists: " + name);
        }

        warehouse.setCode(code);
        warehouse.setName(name);
        warehouse.setAddress(address);

        return toResponse(warehouseRepository.save(warehouse));
    }

    @Transactional
    public WarehouseResponse setActive(UUID id, boolean active) {
        Warehouse warehouse = requireWarehouse(id);
        if (!active && transferRepository.existsActiveTransferForWarehouse(id, ACTIVE_TRANSFER_STATUSES)) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    ErrorCode.WAREHOUSE_HAS_ACTIVE_TRANSFERS,
                    "Cannot deactivate warehouse " + warehouse.getCode() + " while it participates in active transfers");
        }
        warehouse.setActive(active);
        return toResponse(warehouseRepository.save(warehouse));
    }

    @Transactional(readOnly = true)
    public List<StockRowResponse> getWarehouseStock(UUID warehouseId) {
        requireWarehouse(warehouseId);
        return warehouseStockRepository.findAllByWarehouseIdWithProduct(warehouseId).stream()
                .map(ws -> new StockRowResponse(
                        ws.getId().getWarehouseId(),
                        ws.getProduct().getId(),
                        ws.getProduct().getSku(),
                        ws.getProduct().getName(),
                        ws.getProduct().getUnit(),
                        ws.getQuantity(),
                        ws.getReserved(),
                        ws.getAvailable(),
                        ws.getUpdatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<StockMovementResponse> getWarehouseMovements(UUID warehouseId, Pageable pageable) {
        requireWarehouse(warehouseId);
        return movementRepository.findByWarehouseIdWithDetails(warehouseId, pageable)
                .map(m -> new StockMovementResponse(
                        m.getId(),
                        m.getWarehouse().getId(),
                        m.getWarehouse().getCode(),
                        m.getProduct().getId(),
                        m.getProduct().getSku(),
                        m.getProduct().getName(),
                        m.getProduct().getUnit(),
                        m.getType().name(),
                        m.getQuantityChange(),
                        m.getQuantityBefore(),
                        m.getQuantityAfter(),
                        m.getTransfer() != null ? m.getTransfer().getId() : null,
                        m.getTransfer() != null ? m.getTransfer().getTransferNumber() : null,
                        m.getReason(),
                        m.getCreatedAt()));
    }

    public Warehouse requireWarehouse(UUID id) {
        return warehouseRepository.findById(id)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.WAREHOUSE_NOT_FOUND,
                        "Warehouse not found: " + id));
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private WarehouseResponse toResponse(Warehouse w) {
        return new WarehouseResponse(w.getId(), w.getCode(), w.getName(), w.getAddress(), w.isActive(), w.getCreatedAt());
    }
}
