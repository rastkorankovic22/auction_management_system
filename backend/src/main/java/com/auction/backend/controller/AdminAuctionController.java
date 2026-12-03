package com.auction.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.auction.backend.dto.AdminStatsResponse;
import com.auction.backend.dto.AuctionDetailResponse;
import com.auction.backend.dto.AuctionSummaryResponse;
import com.auction.backend.dto.CreateAuctionRequest;
import com.auction.backend.dto.UpdateAuctionRequest;
import com.auction.backend.model.AuctionStatus;
import com.auction.backend.service.AdminAuctionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminAuctionController {

    private final AdminAuctionService adminAuctionService;

    public AdminAuctionController(AdminAuctionService adminAuctionService) {
        this.adminAuctionService = adminAuctionService;
    }

    @GetMapping("/auctions")
    public List<AuctionSummaryResponse> list(
            @RequestParam(required = false) AuctionStatus status,
            @RequestParam(required = false) Long organizerId) {
        return adminAuctionService.list(status, organizerId);
    }

    @GetMapping("/auctions/{id}")
    public AuctionDetailResponse detail(@PathVariable Long id) {
        return adminAuctionService.getById(id);
    }

    @PostMapping("/auctions")
    public ResponseEntity<AuctionSummaryResponse> create(@Valid @RequestBody CreateAuctionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminAuctionService.create(request));
    }

    @PutMapping("/auctions/{id}")
    public AuctionSummaryResponse update(@PathVariable Long id, @Valid @RequestBody UpdateAuctionRequest request) {
        return adminAuctionService.update(id, request);
    }

    @PatchMapping("/auctions/{id}/cancel")
    public AuctionSummaryResponse cancel(@PathVariable Long id) {
        return adminAuctionService.cancel(id);
    }

    @DeleteMapping("/auctions/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        adminAuctionService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stats")
    public AdminStatsResponse stats() {
        return adminAuctionService.stats();
    }
}