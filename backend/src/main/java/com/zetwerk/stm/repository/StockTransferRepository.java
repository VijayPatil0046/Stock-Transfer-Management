package com.zetwerk.stm.repository;

import com.zetwerk.stm.domain.StockTransfer;
import com.zetwerk.stm.domain.TransferStatus;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockTransferRepository
        extends JpaRepository<StockTransfer, UUID>, JpaSpecificationExecutor<StockTransfer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT t FROM StockTransfer t
            JOIN FETCH t.sourceWarehouse
            JOIN FETCH t.destinationWarehouse
            WHERE t.id = :id
            """)
    Optional<StockTransfer> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT t FROM StockTransfer t
            JOIN FETCH t.sourceWarehouse
            JOIN FETCH t.destinationWarehouse
            WHERE t.id = :id
            """)
    Optional<StockTransfer> findByIdWithWarehouses(@Param("id") UUID id);

    @Query("""
            SELECT CASE WHEN COUNT(t) > 0 THEN true ELSE false END
            FROM StockTransfer t
            WHERE t.status IN :activeStatuses
              AND (t.sourceWarehouse.id = :warehouseId OR t.destinationWarehouse.id = :warehouseId)
            """)
    boolean existsActiveTransferForWarehouse(
            @Param("warehouseId") UUID warehouseId,
            @Param("activeStatuses") Collection<TransferStatus> activeStatuses);

    @Query(value = "SELECT nextval('transfer_number_seq')", nativeQuery = true)
    long nextTransferSequence();

    @Query("SELECT t.status, COUNT(t) FROM StockTransfer t GROUP BY t.status")
    List<Object[]> countGroupedByStatus();
}
