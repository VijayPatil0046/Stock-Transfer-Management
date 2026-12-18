package com.zetwerk.stm.repository;

import com.zetwerk.stm.domain.TransferStatusHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransferStatusHistoryRepository extends JpaRepository<TransferStatusHistory, UUID> {

    List<TransferStatusHistory> findAllByTransferIdOrderByChangedAtAsc(UUID transferId);
}
