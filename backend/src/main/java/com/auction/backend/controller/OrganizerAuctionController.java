package com.auction.backend.controller;

import com.auction.backend.dto.AuctionDetailResponse;
import com.auction.backend.dto.AuctionItemDetailResponse;
import com.auction.backend.dto.AuctionSummaryResponse;
import com.auction.backend.dto.BidSummaryResponse;
import com.auction.backend.dto.CreateBidRequest;
import com.auction.backend.dto.CreateItemRequest;
import com.auction.backend.dto.UpdateItemRequest;
import com.auction.backend.security.AuthUser;
import com.auction.backend.service.OrganizerAuctionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/organizer")
public class OrganizerAuctionController {

    private final OrganizerAuctionService service;

    public OrganizerAuctionController(OrganizerAuctionService service) {
        this.service = service;
    }

    @GetMapping("/auctions")
    public List<AuctionSummaryResponse> myAuctions(@AuthenticationPrincipal AuthUser authUser) {
        return service.myAuctions(authUser.getUser());
    }

    @GetMapping("/auctions/{id}")
    public AuctionDetailResponse auctionDetail(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser authUser) {
        return service.getAuction(id, authUser.getUser());
    }

    @PatchMapping("/auctions/{id}/start")
    public AuctionSummaryResponse startAuction(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser authUser) {
        return service.startAuction(id, authUser.getUser());
    }

    @PatchMapping("/auctions/{id}/close")
    public AuctionSummaryResponse closeAuction(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser authUser) {
        return service.closeAuction(id, authUser.getUser());
    }

    @PostMapping("/auctions/{id}/items")
    public ResponseEntity<AuctionItemDetailResponse> addItem(
            @PathVariable Long id,
            @Valid @RequestBody CreateItemRequest request,
            @AuthenticationPrincipal AuthUser authUser) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addItem(id, request, authUser.getUser()));
    }

    @PutMapping("/items/{itemId}")
    public AuctionItemDetailResponse updateItem(
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateItemRequest request,
            @AuthenticationPrincipal AuthUser authUser) {
        return service.updateItem(itemId, request, authUser.getUser());
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<Void> deleteItem(
            @PathVariable Long itemId,
            @AuthenticationPrincipal AuthUser authUser) {
        service.deleteItem(itemId, authUser.getUser());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/items/{itemId}/close")
    public AuctionItemDetailResponse closeItem(
            @PathVariable Long itemId,
            @AuthenticationPrincipal AuthUser authUser) {
        return service.closeItem(itemId, authUser.getUser());
    }

    @GetMapping("/items/{itemId}/bids")
    public List<BidSummaryResponse> listBids(
            @PathVariable Long itemId,
            @AuthenticationPrincipal AuthUser authUser) {
        return service.listBids(itemId, authUser.getUser());
    }

    @PostMapping("/items/{itemId}/bids")
    public ResponseEntity<BidSummaryResponse> placeBid(
            @PathVariable Long itemId,
            @Valid @RequestBody CreateBidRequest request,
            @AuthenticationPrincipal AuthUser authUser) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.placeBid(itemId, request, authUser.getUser()));
    }
}