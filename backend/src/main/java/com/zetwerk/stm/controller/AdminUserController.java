package com.zetwerk.stm.controller;

import com.zetwerk.stm.dto.AuthDtos.ActiveRequest;
import com.zetwerk.stm.dto.AuthDtos.ManagerRequest;
import com.zetwerk.stm.dto.AuthDtos.ManagerUpdateRequest;
import com.zetwerk.stm.dto.AuthDtos.UserResponse;
import com.zetwerk.stm.service.AdminUserService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public List<UserResponse> listManagers() {
        return adminUserService.listManagers();
    }

    @PostMapping
    public ResponseEntity<UserResponse> createManager(@Valid @RequestBody ManagerRequest request) {
        UserResponse manager = adminUserService.createManager(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(manager.id()).toUri();
        return ResponseEntity.created(location).body(manager);
    }

    @PutMapping("/{id}")
    public UserResponse updateManager(@PathVariable UUID id, @Valid @RequestBody ManagerUpdateRequest request) {
        return adminUserService.updateManager(id, request);
    }

    @PatchMapping("/{id}/active")
    public UserResponse setManagerActive(@PathVariable UUID id, @Valid @RequestBody ActiveRequest request) {
        return adminUserService.setActive(id, request.active());
    }
}
