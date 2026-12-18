package com.zetwerk.stm.service;

import com.zetwerk.stm.domain.AppUser;
import com.zetwerk.stm.dto.AuthDtos.LoginRequest;
import com.zetwerk.stm.dto.AuthDtos.LoginResponse;
import com.zetwerk.stm.dto.AuthDtos.UserResponse;
import com.zetwerk.stm.exception.ApiException;
import com.zetwerk.stm.exception.ErrorCode;
import com.zetwerk.stm.repository.AppUserRepository;
import com.zetwerk.stm.security.AuthenticatedUser;
import com.zetwerk.stm.security.JwtService;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthService(
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        AppUser user = userRepository.findWithWarehouseByEmailIgnoreCase(normalizeEmail(request.email()))
                .orElseThrow(this::invalidCredentials);
        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }
        return issue(user);
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser(AuthenticatedUser principal) {
        AppUser user = userRepository.findWithWarehouseById(principal.id())
                .orElseThrow(this::invalidCredentials);
        if (!user.isActive()) {
            throw invalidCredentials();
        }
        return toResponse(user);
    }

    @Transactional
    public void logout(AuthenticatedUser principal) {
        AppUser user = userRepository.findById(principal.id()).orElseThrow(this::invalidCredentials);
        user.setTokenVersion(user.getTokenVersion() + 1);
        userRepository.save(user);
        auditService.record(principal, "USER_LOGGED_OUT", "USER", user.getId(), "All sessions invalidated");
    }

    private LoginResponse issue(AppUser user) {
        return new LoginResponse(jwtService.issue(user), jwtService.expiresAt(), toResponse(user));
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

    private AuthenticatedUser principal(AppUser user) {
        return new AuthenticatedUser(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getWarehouse() == null ? null : user.getWarehouse().getId(),
                user.getTokenVersion());
    }

    private ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS, "Invalid email or password");
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
