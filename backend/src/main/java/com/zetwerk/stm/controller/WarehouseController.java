package com.zetwerk.stm.controller;

import com.zetwerk.stm.dto.WarehouseDtos.CreateWarehouseRequest;
import com.zetwerk.stm.dto.WarehouseDtos.StockAdjustmentRequest;
import com.zetwerk.stm.dto.WarehouseDtos.StockMovementResponse;
import com.zetwerk.stm.dto.WarehouseDtos.StockRowResponse;
import com.zetwerk.stm.dto.WarehouseDtos.ToggleActiveRequest;
import com.zetwerk.stm.dto.WarehouseDtos.UpdateWarehouseRequest;
import com.zetwerk.stm.dto.WarehouseDtos.WarehouseResponse;
import com.zetwerk.stm.dto.TransferDtos.WarehouseSummary;
import com.zetwerk.stm.service.StockAdjustmentService;
import com.zetwerk.stm.service.WarehouseService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/warehouses")
public class WarehouseController {

    private final WarehouseService warehouseService;
    private final StockAdjustmentService stockAdjustmentService;

    public WarehouseController(WarehouseService warehouseService, StockAdjustmentService stockAdjustmentService) {
        this.warehouseService = warehouseService;
        this.stockAdjustmentService = stockAdjustmentService;
    }

    @PostMapping
    public ResponseEntity<WarehouseResponse> createWarehouse(@Valid @RequestBody CreateWarehouseRequest request) {
        WarehouseResponse created = warehouseService.createWarehouse(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public List<WarehouseResponse> listWarehouses(@RequestParam(required = false) Boolean active) {
        return warehouseService.listWarehouses(active);
    }

    @GetMapping("/transfer-options")
    public List<WarehouseSummary> listTransferOptions() {
        return warehouseService.listTransferOptions();
    }

    @GetMapping("/{id}")
    public WarehouseResponse getWarehouse(@PathVariable UUID id) {
        return warehouseService.getWarehouse(id);
    }

    @PutMapping("/{id}")
    public WarehouseResponse updateWarehouse(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateWarehouseRequest request) {
        return warehouseService.updateWarehouse(id, request);
    }

    @PatchMapping("/{id}/active")
    public WarehouseResponse setActive(
            @PathVariable UUID id,
            @Valid @RequestBody ToggleActiveRequest request) {
        return warehouseService.setActive(id, request.active());
    }

    @GetMapping("/{id}/stock")
    public List<StockRowResponse> getWarehouseStock(@PathVariable UUID id) {
        return warehouseService.getWarehouseStock(id);
    }

    @PostMapping("/{id}/stock-adjustments")
    public StockRowResponse adjustStock(
            @PathVariable UUID id,
            @Valid @RequestBody StockAdjustmentRequest request) {
        return stockAdjustmentService.adjustStock(id, request);
    }

    @GetMapping("/{id}/movements")
    public Page<StockMovementResponse> getWarehouseMovements(
            @PathVariable UUID id,
            @PageableDefault(size = 20, sort = "createdAt", direction = Direction.DESC) Pageable pageable) {
        return warehouseService.getWarehouseMovements(id, pageable);
    }
}
