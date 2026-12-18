package com.zetwerk.stm.repository;

import com.zetwerk.stm.domain.WarehouseStock;
import com.zetwerk.stm.domain.WarehouseStockId;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WarehouseStockRepository extends JpaRepository<WarehouseStock, WarehouseStockId> {

    @Query("""
            SELECT ws FROM WarehouseStock ws
            JOIN FETCH ws.product p
            WHERE ws.warehouse.id = :warehouseId
            ORDER BY p.sku ASC
            """)
    List<WarehouseStock> findAllByWarehouseIdWithProduct(@Param("warehouseId") UUID warehouseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ws FROM WarehouseStock ws WHERE ws.id.warehouseId = :warehouseId AND ws.id.productId = :productId")
    Optional<WarehouseStock> findByIdForUpdate(
            @Param("warehouseId") UUID warehouseId,
            @Param("productId") UUID productId);

    @Modifying
    @Query(value = """
            INSERT INTO warehouse_stock (warehouse_id, product_id, quantity, reserved, version, updated_at)
            VALUES (:warehouseId, :productId, 0, 0, 0, now())
            ON CONFLICT (warehouse_id, product_id) DO NOTHING
            """, nativeQuery = true)
    void ensureStockRowExists(@Param("warehouseId") UUID warehouseId, @Param("productId") UUID productId);

    @Query("""
            SELECT ws FROM WarehouseStock ws
            JOIN FETCH ws.warehouse w
            JOIN FETCH ws.product p
            WHERE w.active = true AND (ws.quantity - ws.reserved) <= :threshold
            ORDER BY (ws.quantity - ws.reserved) ASC, w.code ASC, p.sku ASC
            """)
    List<WarehouseStock> findLowStockItems(@Param("threshold") int threshold);

    @Query("SELECT COALESCE(SUM(ws.quantity), 0) FROM WarehouseStock ws")
    long sumTotalQuantity();

    @Query("SELECT COALESCE(SUM(ws.reserved), 0) FROM WarehouseStock ws")
    long sumTotalReserved();

    @Query("SELECT COALESCE(SUM(ws.quantity - ws.reserved), 0) FROM WarehouseStock ws")
    long sumTotalAvailable();
}
