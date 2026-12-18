package com.zetwerk.stm.controller;

import com.zetwerk.stm.dto.AuthDtos.AuditEventResponse;
import com.zetwerk.stm.security.CurrentUserService;
import com.zetwerk.stm.service.AuditService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/audit-events")
public class AdminAuditController {

    private final AuditService auditService;
    private final CurrentUserService currentUserService;

    public AdminAuditController(AuditService auditService, CurrentUserService currentUserService) {
        this.auditService = auditService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public Page<AuditEventResponse> list(
            @PageableDefault(size = 50, sort = "createdAt", direction = Direction.DESC) Pageable pageable) {
        currentUserService.requireAdmin();
        return auditService.list(pageable);
    }
}
