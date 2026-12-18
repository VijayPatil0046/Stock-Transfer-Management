package com.zetwerk.stm.dto;

import com.zetwerk.stm.domain.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank String password) {}

    public record LoginResponse(String token, Instant expiresAt, UserResponse user) {}

    public record UserResponse(
            UUID id,
            String name,
            String email,
            UserRole role,
            UUID warehouseId,
            String warehouseCode,
            String warehouseName,
            boolean active) {}

    public record ManagerRequest(
            @NotBlank @Size(min = 2, max = 100) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 12, max = 72) String password,
            @NotNull UUID warehouseId) {}

    public record ManagerUpdateRequest(
            @NotBlank @Size(min = 2, max = 100) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotNull UUID warehouseId) {}

    public record ActiveRequest(@NotNull Boolean active) {}

    public record AuditEventResponse(
            UUID id,
            UUID actorUserId,
            String actorName,
            String actorEmail,
            String action,
            String entityType,
            UUID entityId,
            String details,
            Instant createdAt) {}
}
