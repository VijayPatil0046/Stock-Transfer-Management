package com.zetwerk.stm.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zetwerk.stm.domain.TransferAction;
import com.zetwerk.stm.domain.UserRole;
import com.zetwerk.stm.exception.ApiException;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class CurrentUserServiceTest {

    private static final UUID SOURCE = UUID.randomUUID();
    private static final UUID DESTINATION = UUID.randomUUID();
    private final CurrentUserService access = new CurrentUserService();

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void managerCanReadOnlyTheirWarehouse() {
        authenticate(manager(SOURCE));

        assertDoesNotThrow(() -> access.requireWarehouseAccess(SOURCE));
        ApiException error = assertThrows(ApiException.class, () -> access.requireWarehouseAccess(DESTINATION));
        assertTrue(error.getStatus().is4xxClientError());
    }

    @Test
    void transferActionsBelongToTheCorrectWarehouse() {
        AuthenticatedUser sourceManager = manager(SOURCE);
        AuthenticatedUser destinationManager = manager(DESTINATION);

        assertFalse(access.canPerformTransferAction(sourceManager, SOURCE, DESTINATION, TransferAction.APPROVE));
        assertFalse(access.canPerformTransferAction(sourceManager, SOURCE, DESTINATION, TransferAction.REJECT));
        assertTrue(access.canPerformTransferAction(sourceManager, SOURCE, DESTINATION, TransferAction.DISPATCH));
        assertTrue(access.canPerformTransferAction(sourceManager, SOURCE, DESTINATION, TransferAction.CANCEL));

        assertTrue(access.canPerformTransferAction(destinationManager, SOURCE, DESTINATION, TransferAction.APPROVE));
        assertTrue(access.canPerformTransferAction(destinationManager, SOURCE, DESTINATION, TransferAction.REJECT));
        assertTrue(access.canPerformTransferAction(destinationManager, SOURCE, DESTINATION, TransferAction.COMPLETE));
        assertFalse(access.canPerformTransferAction(destinationManager, SOURCE, DESTINATION, TransferAction.DISPATCH));
        assertFalse(access.canPerformTransferAction(manager(UUID.randomUUID()), SOURCE, DESTINATION, TransferAction.COMPLETE));
    }

    @Test
    void adminCanPerformActionsAcrossWarehouses() {
        AuthenticatedUser admin = new AuthenticatedUser(
                UUID.randomUUID(), "Admin", "admin@example.test", UserRole.ADMIN, null, 0);

        for (TransferAction action : TransferAction.values()) {
            assertTrue(access.canPerformTransferAction(admin, SOURCE, DESTINATION, action));
        }
    }

    private AuthenticatedUser manager(UUID warehouseId) {
        return new AuthenticatedUser(
                UUID.randomUUID(), "Manager", "manager@example.test", UserRole.WAREHOUSE_MANAGER, warehouseId, 0);
    }

    private void authenticate(AuthenticatedUser user) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, java.util.List.of()));
    }
}
