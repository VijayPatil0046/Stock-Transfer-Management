package com.zetwerk.stm.domain;

import com.zetwerk.stm.exception.ApiException;
import com.zetwerk.stm.exception.ErrorCode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class TransferStateMachine {

    private static final Map<TransferStatus, Map<TransferAction, TransferStatus>> TRANSITIONS =
            new EnumMap<>(TransferStatus.class);

    static {
        Map<TransferAction, TransferStatus> pending = new EnumMap<>(TransferAction.class);
        pending.put(TransferAction.APPROVE, TransferStatus.APPROVED);
        pending.put(TransferAction.REJECT, TransferStatus.REJECTED);
        pending.put(TransferAction.CANCEL, TransferStatus.CANCELLED);
        TRANSITIONS.put(TransferStatus.PENDING, Map.copyOf(pending));

        Map<TransferAction, TransferStatus> approved = new EnumMap<>(TransferAction.class);
        approved.put(TransferAction.DISPATCH, TransferStatus.IN_TRANSIT);
        approved.put(TransferAction.CANCEL, TransferStatus.CANCELLED);
        TRANSITIONS.put(TransferStatus.APPROVED, Map.copyOf(approved));

        Map<TransferAction, TransferStatus> inTransit = new EnumMap<>(TransferAction.class);
        inTransit.put(TransferAction.COMPLETE, TransferStatus.COMPLETED);
        TRANSITIONS.put(TransferStatus.IN_TRANSIT, Map.copyOf(inTransit));

        TRANSITIONS.put(TransferStatus.COMPLETED, Map.of());
        TRANSITIONS.put(TransferStatus.REJECTED, Map.of());
        TRANSITIONS.put(TransferStatus.CANCELLED, Map.of());
    }

    public TransferStatus transition(TransferStatus currentStatus, TransferAction action) {
        Map<TransferAction, TransferStatus> allowed = TRANSITIONS.getOrDefault(currentStatus, Map.of());
        TransferStatus next = allowed.get(action);
        if (next == null) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    ErrorCode.INVALID_STATUS_TRANSITION,
                    "Action " + action + " is not permitted when transfer is in status " + currentStatus);
        }
        return next;
    }

    public List<TransferAction> allowedActions(TransferStatus status) {
        return switch (status) {
            case PENDING -> List.of(TransferAction.APPROVE, TransferAction.REJECT, TransferAction.CANCEL);
            case APPROVED -> List.of(TransferAction.DISPATCH, TransferAction.CANCEL);
            case IN_TRANSIT -> List.of(TransferAction.COMPLETE);
            case COMPLETED, REJECTED, CANCELLED -> List.of();
        };
    }

    public boolean releasesReservation(TransferStatus targetStatus) {
        return targetStatus == TransferStatus.REJECTED || targetStatus == TransferStatus.CANCELLED;
    }

    public boolean commitsStock(TransferStatus targetStatus) {
        return targetStatus == TransferStatus.COMPLETED;
    }
}
