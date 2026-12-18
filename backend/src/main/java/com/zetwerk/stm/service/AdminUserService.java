package com.zetwerk.stm.service;

import com.zetwerk.stm.domain.AppUser;
import com.zetwerk.stm.domain.UserRole;
import com.zetwerk.stm.domain.Warehouse;
import com.zetwerk.stm.dto.AuthDtos.ManagerRequest;
import com.zetwerk.stm.dto.AuthDtos.ManagerUpdateRequest;
import com.zetwerk.stm.dto.AuthDtos.UserResponse;
import com.zetwerk.stm.exception.ApiException;
import com.zetwerk.stm.exception.ErrorCode;
import com.zetwerk.stm.repository.AppUserRepository;
import com.zetwerk.stm.repository.WarehouseRepository;
import com.zetwerk.stm.security.AuthenticatedUser;
import com.zetwerk.stm.security.CurrentUserService;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminUserService {

    private final AppUserRepository userRepository;
    private final WarehouseRepository warehouseRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;

    public AdminUserService(
            AppUserRepository userRepository,
            WarehouseRepository warehouseRepository,
            PasswordEncoder passwordEncoder,
            CurrentUserService currentUserService,
            AuditService auditService) {
        this.userRepository = userRepository;
        this.warehouseRepository = warehouseRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listManagers() {
        currentUserService.requireAdmin();
        return userRepository.findAllByRoleOrderByCreatedAtDesc(UserRole.WAREHOUSE_MANAGER)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public UserResponse createManager(ManagerRequest request) {
        AuthenticatedUser actor = requireAdmin();
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email);
        validatePasswordBytes(request.password());

        AppUser manager = new AppUser();
        manager.setName(request.name().trim());
        manager.setEmail(email);
        manager.setPasswordHash(passwordEncoder.encode(request.password()));
        manager.setRole(UserRole.WAREHOUSE_MANAGER);
        manager.setWarehouse(requireActiveWarehouse(request.warehouseId()));
        manager.setActive(true);
        manager = userRepository.save(manager);
        auditService.record(actor, "MANAGER_CREATED", "USER", manager.getId(), "Manager account created and assigned to " + manager.getWarehouse().getCode());
        return toResponse(manager);
    }

    @Transactional
    public UserResponse updateManager(UUID id, ManagerUpdateRequest request) {
        AuthenticatedUser actor = requireAdmin();
        AppUser manager = requireManager(id);
        String email = normalizeEmail(request.email());
        if (!manager.getEmail().equals(email)) {
            ensureEmailAvailable(email);
        }
        Warehouse warehouse = requireActiveWarehouse(request.warehouseId());
        manager.setName(request.name().trim());
        manager.setEmail(email);
        manager.setWarehouse(warehouse);
        manager = userRepository.save(manager);
        auditService.record(actor, "MANAGER_UPDATED", "USER", manager.getId(), "Manager profile or warehouse assignment updated");
        return toResponse(manager);
    }

    @Transactional
    public UserResponse setActive(UUID id, boolean active) {
        AuthenticatedUser actor = requireAdmin();
        AppUser manager = requireManager(id);
        manager.setActive(active);
        manager.setTokenVersion(manager.getTokenVersion() + 1);
        manager = userRepository.save(manager);
        auditService.record(actor, active ? "MANAGER_ACTIVATED" : "MANAGER_DEACTIVATED", "USER", manager.getId(), "Manager account active=" + active);
        return toResponse(manager);
    }

    private AuthenticatedUser requireAdmin() {
        currentUserService.requireAdmin();
        return currentUserService.requireUser();
    }

    private AppUser requireManager(UUID id) {
        AppUser user = userRepository.findWithWarehouseById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.USER_NOT_FOUND, "Manager not found"));
        if (user.getRole() != UserRole.WAREHOUSE_MANAGER) {
            throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.USER_NOT_FOUND, "Manager not found");
        }
        return user;
    }

    private Warehouse requireActiveWarehouse(UUID id) {
        Warehouse warehouse = warehouseRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.WAREHOUSE_NOT_FOUND, "Warehouse not found"));
        if (!warehouse.isActive()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCode.WAREHOUSE_INACTIVE, "Managers must be assigned to an active warehouse");
        }
        return warehouse;
    }

    private void ensureEmailAvailable(String email) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, ErrorCode.DUPLICATE_CODE, "Email address is already in use");
        }
    }

    private void validatePasswordBytes(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR, "Password must not exceed 72 UTF-8 bytes");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private UserResponse toResponse(AppUser user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getWarehouse() == null ? null : user.getWarehouse().getId(),
                user.getWarehouse() == null ? null : user.getWarehouse().getCode(),
                user.getWarehouse() == null ? null : user.getWarehouse().getName(),
                user.isActive());
    }
}
