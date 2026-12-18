package com.zetwerk.stm.security;

import com.zetwerk.stm.domain.UserRole;
import java.util.UUID;

public record AuthenticatedUser(
        UUID id,
        String name,
        String email,
        UserRole role,
        UUID warehouseId,
        int tokenVersion) {}
