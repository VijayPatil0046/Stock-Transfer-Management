package com.zetwerk.stm.domain;

public enum TransferStatus {
    PENDING,
    APPROVED,
    IN_TRANSIT,
    COMPLETED,
    REJECTED,
    CANCELLED;

    public boolean isTerminal() {
        return this == COMPLETED || this == REJECTED || this == CANCELLED;
    }
}
