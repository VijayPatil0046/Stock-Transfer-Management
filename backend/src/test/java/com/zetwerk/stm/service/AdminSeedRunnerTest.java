package com.zetwerk.stm.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.zetwerk.stm.domain.AppUser;
import com.zetwerk.stm.domain.UserRole;
import com.zetwerk.stm.repository.AppUserRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

class AdminSeedRunnerTest {

    @Test
    void seedsAdminWhenNoAdminExists() throws Exception {
        AppUserRepository userRepository = org.mockito.Mockito.mock(AppUserRepository.class);
        PasswordEncoder passwordEncoder = org.mockito.Mockito.mock(PasswordEncoder.class);
        AuditService auditService = org.mockito.Mockito.mock(AuditService.class);
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(false);
        when(passwordEncoder.encode("configured-admin-password"))
                .thenReturn("encoded-password");
        when(userRepository.saveAndFlush(any(AppUser.class))).thenAnswer(invocation -> {
            AppUser user = invocation.getArgument(0);
            user.setId(UUID.randomUUID());
            return user;
        });

        AdminSeedRunner runner = new AdminSeedRunner(
                userRepository,
                passwordEncoder,
                auditService,
                "StockFlow Administrator",
                "ADMIN@GMAIL.COM",
                "configured-admin-password");
        runner.run(new DefaultApplicationArguments(new String[0]));

        org.mockito.ArgumentCaptor<AppUser> userCaptor = org.mockito.ArgumentCaptor.forClass(AppUser.class);
        verify(userRepository).saveAndFlush(userCaptor.capture());
        AppUser seeded = userCaptor.getValue();
        assertEquals("admin@gmail.com", seeded.getEmail());
        assertEquals(UserRole.ADMIN, seeded.getRole());
        assertEquals("encoded-password", seeded.getPasswordHash());
        verify(auditService).record(
                isNull(),
                org.mockito.ArgumentMatchers.eq("ADMIN_SEEDED"),
                org.mockito.ArgumentMatchers.eq("USER"),
                any(UUID.class),
                org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void doesNotChangeExistingAdmin() throws Exception {
        AppUserRepository userRepository = org.mockito.Mockito.mock(AppUserRepository.class);
        PasswordEncoder passwordEncoder = org.mockito.Mockito.mock(PasswordEncoder.class);
        AuditService auditService = org.mockito.Mockito.mock(AuditService.class);
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(true);

        AdminSeedRunner runner = new AdminSeedRunner(
                userRepository,
                passwordEncoder,
                auditService,
                "StockFlow Administrator",
                "admin@gmail.com",
                "configured-admin-password");
        runner.run(new DefaultApplicationArguments(new String[0]));

        verify(userRepository, never()).saveAndFlush(any(AppUser.class));
        verify(passwordEncoder, never()).encode(any());
        verify(auditService, never()).record(any(), any(), any(), any(), any());
    }

    @Test
    void rejectsPasswordThatDoesNotMeetMinimumLength() {
        AdminSeedRunner runner = new AdminSeedRunner(
                org.mockito.Mockito.mock(AppUserRepository.class),
                org.mockito.Mockito.mock(PasswordEncoder.class),
                org.mockito.Mockito.mock(AuditService.class),
                "StockFlow Administrator",
                "admin@gmail.com",
                "short");

        assertThrows(
                IllegalStateException.class,
                () -> runner.run(new DefaultApplicationArguments(new String[0])));
    }
}
