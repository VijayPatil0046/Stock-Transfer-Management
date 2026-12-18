package com.zetwerk.stm.repository;

import com.zetwerk.stm.domain.StockMovement;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {

    @Query(
            value = """
                    SELECT m FROM StockMovement m
                    JOIN FETCH m.product p
                    JOIN FETCH m.warehouse w
                    LEFT JOIN FETCH m.transfer t
                    WHERE m.warehouse.id = :warehouseId
                    ORDER BY m.createdAt DESC
                    """,
            countQuery = "SELECT COUNT(m) FROM StockMovement m WHERE m.warehouse.id = :warehouseId")
    Page<StockMovement> findByWarehouseIdWithDetails(@Param("warehouseId") UUID warehouseId, Pageable pageable);

    @Query("""
            SELECT m FROM StockMovement m
            JOIN FETCH m.product p
            JOIN FETCH m.warehouse w
            WHERE m.transfer.id = :transferId
            ORDER BY m.createdAt ASC, w.code ASC, p.sku ASC
            """)
    List<StockMovement> findAllByTransferIdWithDetails(@Param("transferId") UUID transferId);
}
