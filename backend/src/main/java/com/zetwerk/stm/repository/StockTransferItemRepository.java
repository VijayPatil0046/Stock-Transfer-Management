package com.zetwerk.stm.repository;

import com.zetwerk.stm.domain.StockTransferItem;
import com.zetwerk.stm.domain.TransferStatus;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockTransferItemRepository extends JpaRepository<StockTransferItem, UUID> {

    @Query("""
            SELECT i FROM StockTransferItem i
            JOIN FETCH i.product p
            WHERE i.transfer.id = :transferId
            ORDER BY p.sku ASC
            """)
    List<StockTransferItem> findAllByTransferIdWithProduct(@Param("transferId") UUID transferId);

    @Query("""
            SELECT i FROM StockTransferItem i
            JOIN FETCH i.product p
            WHERE i.transfer.id IN :transferIds
            """)
    List<StockTransferItem> findAllByTransferIdInWithProduct(@Param("transferIds") Collection<UUID> transferIds);

    @Query("""
            SELECT COALESCE(SUM(i.quantity), 0)
            FROM StockTransferItem i
            WHERE i.transfer.sourceWarehouse.id = :warehouseId
              AND i.product.id = :productId
              AND i.transfer.status IN :activeStatuses
            """)
    int sumOpenOutgoingQuantity(
            @Param("warehouseId") UUID warehouseId,
            @Param("productId") UUID productId,
            @Param("activeStatuses") Collection<TransferStatus> activeStatuses);
}
