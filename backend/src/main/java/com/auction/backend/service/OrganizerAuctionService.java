package com.auction.backend.service;

import com.auction.backend.dto.AuctionDetailResponse;
import com.auction.backend.dto.AuctionItemDetailResponse;
import com.auction.backend.dto.AuctionSummaryResponse;
import com.auction.backend.dto.BidSummaryResponse;
import com.auction.backend.dto.CreateBidRequest;
import com.auction.backend.dto.CreateItemRequest;
import com.auction.backend.dto.UpdateItemRequest;
import com.auction.backend.exception.ConflictException;
import com.auction.backend.exception.NotFoundException;
import com.auction.backend.model.Auction;
import com.auction.backend.model.AuctionItem;
import com.auction.backend.model.AuctionStatus;
import com.auction.backend.model.Bid;
import com.auction.backend.model.ItemStatus;
import com.auction.backend.model.User;
import com.auction.backend.repository.AuctionItemRepository;
import com.auction.backend.repository.AuctionRepository;
import com.auction.backend.repository.BidRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class OrganizerAuctionService {

    private final AuctionRepository auctionRepository;
    private final AuctionItemRepository auctionItemRepository;
    private final BidRepository bidRepository;

    public OrganizerAuctionService(
            AuctionRepository auctionRepository,
            AuctionItemRepository auctionItemRepository,
            BidRepository bidRepository) {
        this.auctionRepository = auctionRepository;
        this.auctionItemRepository = auctionItemRepository;
        this.bidRepository = bidRepository;
    }

    @Transactional(readOnly = true)
    public List<AuctionSummaryResponse> myAuctions(User currentUser) {
        return auctionRepository.findByOrganizerId(currentUser.getId()).stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public AuctionDetailResponse getAuction(Long auctionId, User currentUser) {
        Auction auction = findOwnedAuction(auctionId, currentUser);
        List<AuctionItem> items = auctionItemRepository.findByAuctionIdOrderByLotNumberAsc(auctionId);
        List<Long> itemIds = items.stream().map(AuctionItem::getId).toList();

        Map<Long, List<BidSummaryResponse>> bidsByItem = itemIds.isEmpty()
                ? Map.of()
                : bidRepository.findByItemIdInOrderByPlacedAtAsc(itemIds).stream()
                        .collect(Collectors.groupingBy(
                                bid -> bid.getItem().getId(),
                                Collectors.mapping(this::toBidSummary, Collectors.toList())));

        List<AuctionItemDetailResponse> itemDtos = items.stream()
                .map(item -> toItemDetail(item, bidsByItem.getOrDefault(item.getId(), List.of())))
                .toList();

        BigDecimal totalRevenue = items.stream()
                .filter(item -> item.getStatus() == ItemStatus.SOLD)
                .map(AuctionItem::getCurrentPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new AuctionDetailResponse(
                auction.getId(),
                auction.getTitle(),
                auction.getDescription(),
                auction.getCategory(),
                auction.getStartTime(),
                auction.getEndTime(),
                auction.getStatus(),
                auction.getOrganizer().getId(),
                auction.getOrganizer().getFullName(),
                auction.getCreatedAt(),
                auction.getClosedAt(),
                totalRevenue,
                itemDtos);
    }

    @Transactional
    public AuctionSummaryResponse startAuction(Long auctionId, User currentUser) {
        Auction auction = findOwnedAuction(auctionId, currentUser);
        if (auction.getStatus() != AuctionStatus.DRAFT) {
            throw new ConflictException("Only DRAFT auctions can be started");
        }
        auction.setStatus(AuctionStatus.ACTIVE);
        return toSummary(auctionRepository.save(auction));
    }

    @Transactional
    public AuctionSummaryResponse closeAuction(Long auctionId, User currentUser) {
        Auction auction = findOwnedAuction(auctionId, currentUser);
        if (auction.getStatus() != AuctionStatus.ACTIVE) {
            throw new ConflictException("Only ACTIVE auctions can be closed");
        }
        List<AuctionItem> items = auctionItemRepository.findByAuctionIdOrderByLotNumberAsc(auctionId);
        if (items.isEmpty()) {
            throw new ConflictException("Cannot close an auction with no items");
        }
        for (AuctionItem item : items) {
            if (item.getStatus() == ItemStatus.OPEN) {
                finalizeItem(item);
                auctionItemRepository.save(item);
            }
        }
        auction.setStatus(AuctionStatus.CLOSED);
        auction.setClosedAt(LocalDateTime.now());
        return toSummary(auctionRepository.save(auction));
    }

    @Transactional
    public AuctionItemDetailResponse addItem(Long auctionId, CreateItemRequest request, User currentUser) {
        Auction auction = findOwnedAuction(auctionId, currentUser);
        if (auction.getStatus() == AuctionStatus.CLOSED || auction.getStatus() == AuctionStatus.CANCELLED) {
            throw new ConflictException("Cannot add items to a closed or cancelled auction");
        }
        if (auctionItemRepository.existsByAuctionIdAndLotNumber(auctionId, request.lotNumber())) {
            throw new ConflictException("Lot number already exists in this auction");
        }

        AuctionItem item = new AuctionItem();
        item.setAuction(auction);
        item.setLotNumber(request.lotNumber());
        item.setTitle(request.title().trim());
        item.setDescription(request.description());
        item.setStartingPrice(request.startingPrice());
        item.setMinIncrement(request.minIncrement());
        item.setCurrentPrice(request.startingPrice());
        item.setStatus(ItemStatus.OPEN);

        AuctionItem saved = auctionItemRepository.save(item);
        return toItemDetail(saved, List.of());
    }

    @Transactional
    public AuctionItemDetailResponse updateItem(Long itemId, UpdateItemRequest request, User currentUser) {
        AuctionItem item = findOwnedItem(itemId, currentUser);
        Auction auction = item.getAuction();
        if (auction.getStatus() != AuctionStatus.DRAFT) {
            throw new ConflictException("Items can only be edited in DRAFT phase");
        }
        if (auctionItemRepository.existsByAuctionIdAndLotNumberAndIdNot(auction.getId(), request.lotNumber(), itemId)) {
            throw new ConflictException("Lot number already exists in this auction");
        }

        item.setLotNumber(request.lotNumber());
        item.setTitle(request.title().trim());
        item.setDescription(request.description());
        item.setStartingPrice(request.startingPrice());
        item.setMinIncrement(request.minIncrement());
        item.setCurrentPrice(request.startingPrice());

        AuctionItem saved = auctionItemRepository.save(item);
        return toItemDetail(saved, List.of());
    }

    @Transactional
    public void deleteItem(Long itemId, User currentUser) {
        AuctionItem item = findOwnedItem(itemId, currentUser);
        if (item.getAuction().getStatus() != AuctionStatus.DRAFT) {
            throw new ConflictException("Items can only be deleted in DRAFT phase");
        }
        auctionItemRepository.delete(item);
    }

    @Transactional
    public AuctionItemDetailResponse closeItem(Long itemId, User currentUser) {
        AuctionItem item = findOwnedItem(itemId, currentUser);
        if (item.getAuction().getStatus() != AuctionStatus.ACTIVE) {
            throw new ConflictException("Items can only be closed while auction is ACTIVE");
        }
        if (item.getStatus() != ItemStatus.OPEN) {
            throw new ConflictException("Item is already closed");
        }
        finalizeItem(item);
        AuctionItem saved = auctionItemRepository.save(item);
        List<BidSummaryResponse> bids = bidRepository.findByItemIdOrderByPlacedAtAsc(itemId).stream()
                .map(this::toBidSummary)
                .toList();
        return toItemDetail(saved, bids);
    }

    @Transactional(readOnly = true)
    public List<BidSummaryResponse> listBids(Long itemId, User currentUser) {
        findOwnedItem(itemId, currentUser);
        return bidRepository.findByItemIdOrderByPlacedAtAsc(itemId).stream()
                .map(this::toBidSummary)
                .toList();
    }

    @Transactional
    public BidSummaryResponse placeBid(Long itemId, CreateBidRequest request, User currentUser) {
        AuctionItem item = findOwnedItem(itemId, currentUser);
        if (item.getAuction().getStatus() != AuctionStatus.ACTIVE) {
            throw new ConflictException("Bids are only allowed when auction is ACTIVE");
        }
        if (item.getStatus() != ItemStatus.OPEN) {
            throw new ConflictException("Bids are only allowed on OPEN items");
        }

        boolean hasBids = !bidRepository.findByItemIdOrderByPlacedAtAsc(itemId).isEmpty();
        BigDecimal minimumRequired = hasBids
                ? item.getCurrentPrice().add(item.getMinIncrement())
                : item.getStartingPrice();

        if (request.amount().compareTo(minimumRequired) < 0) {
            throw new ConflictException("Bid amount must be at least " + minimumRequired);
        }

        Bid bid = new Bid();
        bid.setItem(item);
        bid.setBidderName(request.bidderName().trim());
        bid.setBidderContact(request.bidderContact());
        bid.setAmount(request.amount());

        item.setCurrentPrice(request.amount());
        auctionItemRepository.save(item);

        return toBidSummary(bidRepository.save(bid));
    }

    private void finalizeItem(AuctionItem item) {
        bidRepository.findTopByItemIdOrderByAmountDesc(item.getId()).ifPresentOrElse(
                topBid -> {
                    item.setStatus(ItemStatus.SOLD);
                    item.setWinnerName(topBid.getBidderName());
                },
                () -> item.setStatus(ItemStatus.UNSOLD));
    }

    private Auction findOwnedAuction(Long auctionId, User currentUser) {
        Auction auction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new NotFoundException("Auction not found"));
        if (!auction.getOrganizer().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You do not have access to this auction");
        }
        return auction;
    }

    private AuctionItem findOwnedItem(Long itemId, User currentUser) {
        AuctionItem item = auctionItemRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Item not found"));
        if (!item.getAuction().getOrganizer().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You do not have access to this item");
        }
        return item;
    }

    private AuctionSummaryResponse toSummary(Auction auction) {
        return new AuctionSummaryResponse(
                auction.getId(),
                auction.getTitle(),
                auction.getCategory(),
                auction.getStartTime(),
                auction.getEndTime(),
                auction.getStatus(),
                auction.getOrganizer().getId(),
                auction.getOrganizer().getFullName(),
                auction.getCreatedAt(),
                auction.getClosedAt());
    }

    private AuctionItemDetailResponse toItemDetail(AuctionItem item, List<BidSummaryResponse> bids) {
        return new AuctionItemDetailResponse(
                item.getId(),
                item.getLotNumber(),
                item.getTitle(),
                item.getDescription(),
                item.getStartingPrice(),
                item.getMinIncrement(),
                item.getCurrentPrice(),
                item.getWinnerName(),
                item.getStatus(),
                bids);
    }

    private BidSummaryResponse toBidSummary(Bid bid) {
        return new BidSummaryResponse(
                bid.getId(),
                bid.getBidderName(),
                bid.getBidderContact(),
                bid.getAmount(),
                bid.getPlacedAt());
    }
}