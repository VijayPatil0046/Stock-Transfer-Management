package com.zetwerk.stm.security;

import com.zetwerk.stm.domain.TransferAction;
import com.zetwerk.stm.domain.UserRole;
import com.zetwerk.stm.exception.ApiException;
import com.zetwerk.stm.exception.ErrorCode;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {

    public AuthenticatedUser requireUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS, "Authentication is required");
        }
        return user;
    }

    public void requireAdmin() {
        if (requireUser().role() != UserRole.ADMIN) {
            throw forbidden();
        }
    }

    public void requireWarehouseAccess(UUID warehouseId) {
        AuthenticatedUser user = requireUser();
        if (user.role() != UserRole.ADMIN && !warehouseId.equals(user.warehouseId())) {
            throw forbidden();
        }
    }

    public boolean isAdmin() {
        return requireUser().role() == UserRole.ADMIN;
    }

    public boolean ownsWarehouse(UUID warehouseId) {
        AuthenticatedUser user = requireUser();
        return user.role() == UserRole.WAREHOUSE_MANAGER && warehouseId.equals(user.warehouseId());
    }

    public void requireTransferAccess(UUID sourceWarehouseId, UUID destinationWarehouseId) {
        AuthenticatedUser user = requireUser();
        if (user.role() == UserRole.WAREHOUSE_MANAGER
                && !user.warehouseId().equals(sourceWarehouseId)
                && !user.warehouseId().equals(destinationWarehouseId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.TRANSFER_NOT_FOUND, "Transfer not found");
        }
    }

    public boolean canPerformTransferAction(
            AuthenticatedUser user,
            UUID sourceWarehouseId,
            UUID destinationWarehouseId,
            TransferAction action) {
        if (user.role() == UserRole.ADMIN) {
            return true;
        }
        boolean isSource = user.warehouseId().equals(sourceWarehouseId);
        boolean isDestination = user.warehouseId().equals(destinationWarehouseId);
        return switch (action) {
            case APPROVE, REJECT, COMPLETE -> isDestination;
            case DISPATCH, CANCEL -> isSource;
        };
    }

    private ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN, "You are not allowed to perform this operation");
    }
}
