package com.zetwerk.stm.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.zetwerk.stm.exception.ApiException;
import com.zetwerk.stm.exception.ErrorCode;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TransferStateMachineTest {

    private final TransferStateMachine stateMachine = new TransferStateMachine();

    @Test
    void allowsOnlyDefinedStatusActionPairs() {
        Map<TransferStatus, Map<TransferAction, TransferStatus>> expected = new EnumMap<>(TransferStatus.class);
        expected.put(TransferStatus.PENDING, Map.of(
                TransferAction.APPROVE, TransferStatus.APPROVED,
                TransferAction.REJECT, TransferStatus.REJECTED,
                TransferAction.CANCEL, TransferStatus.CANCELLED));
        expected.put(TransferStatus.APPROVED, Map.of(
                TransferAction.DISPATCH, TransferStatus.IN_TRANSIT,
                TransferAction.CANCEL, TransferStatus.CANCELLED));
        expected.put(TransferStatus.IN_TRANSIT, Map.of(TransferAction.COMPLETE, TransferStatus.COMPLETED));
        expected.put(TransferStatus.COMPLETED, Map.of());
        expected.put(TransferStatus.REJECTED, Map.of());
        expected.put(TransferStatus.CANCELLED, Map.of());

        for (TransferStatus status : TransferStatus.values()) {
            for (TransferAction action : TransferAction.values()) {
                TransferStatus nextStatus = expected.get(status).get(action);
                if (nextStatus == null) {
                    ApiException exception = assertThrows(
                            ApiException.class,
                            () -> stateMachine.transition(status, action),
                            () -> status + " must reject " + action);
                    assertEquals(ErrorCode.INVALID_STATUS_TRANSITION, exception.getCode());
                } else {
                    assertEquals(nextStatus, stateMachine.transition(status, action));
                }
            }
        }
    }

    @Test
    void reportsActionsThatMatchEachNonTerminalStatus() {
        assertEquals(
                java.util.List.of(TransferAction.APPROVE, TransferAction.REJECT, TransferAction.CANCEL),
                stateMachine.allowedActions(TransferStatus.PENDING));
        assertEquals(
                java.util.List.of(TransferAction.DISPATCH, TransferAction.CANCEL),
                stateMachine.allowedActions(TransferStatus.APPROVED));
        assertEquals(
                java.util.List.of(TransferAction.COMPLETE),
                stateMachine.allowedActions(TransferStatus.IN_TRANSIT));
        assertEquals(java.util.List.of(), stateMachine.allowedActions(TransferStatus.COMPLETED));
        assertEquals(java.util.List.of(), stateMachine.allowedActions(TransferStatus.REJECTED));
        assertEquals(java.util.List.of(), stateMachine.allowedActions(TransferStatus.CANCELLED));
    }
}
