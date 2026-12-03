package com.auction.backend.controller;

import com.auction.backend.dto.CreateOrganizerRequest;
import com.auction.backend.dto.OrganizerResponse;
import com.auction.backend.dto.UpdateStatusRequest;
import com.auction.backend.service.AdminUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public List<OrganizerResponse> list() {
        return adminUserService.list();
    }

    @PostMapping
    public ResponseEntity<OrganizerResponse> create(@Valid @RequestBody CreateOrganizerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminUserService.create(request));
    }

    @PatchMapping("/{id}/status")
    public OrganizerResponse updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateStatusRequest request) {
        return adminUserService.updateStatus(id, request.active());
    }
}
