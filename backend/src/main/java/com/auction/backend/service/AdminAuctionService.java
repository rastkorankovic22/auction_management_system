package com.auction.backend.service;

import com.auction.backend.dto.AdminStatsResponse;
import com.auction.backend.dto.AuctionDetailResponse;
import com.auction.backend.dto.AuctionItemDetailResponse;
import com.auction.backend.dto.AuctionSummaryResponse;
import com.auction.backend.dto.BidSummaryResponse;
import com.auction.backend.dto.CreateAuctionRequest;
import com.auction.backend.dto.OrganizerStatResponse;
import com.auction.backend.dto.UpdateAuctionRequest;
import com.auction.backend.exception.ConflictException;
import com.auction.backend.exception.NotFoundException;
import com.auction.backend.model.Auction;
import com.auction.backend.model.AuctionItem;
import com.auction.backend.model.AuctionStatus;
import com.auction.backend.model.ItemStatus;
import com.auction.backend.model.Role;
import com.auction.backend.model.User;
import com.auction.backend.repository.AuctionItemRepository;
import com.auction.backend.repository.AuctionRepository;
import com.auction.backend.repository.BidRepository;
import com.auction.backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AdminAuctionService {

    private final AuctionRepository auctionRepository;
    private final AuctionItemRepository auctionItemRepository;
    private final BidRepository bidRepository;
    private final UserRepository userRepository;

    public AdminAuctionService(
            AuctionRepository auctionRepository,
            AuctionItemRepository auctionItemRepository,
            BidRepository bidRepository,
            UserRepository userRepository) {
        this.auctionRepository = auctionRepository;
        this.auctionItemRepository = auctionItemRepository;
        this.bidRepository = bidRepository;
        this.userRepository = userRepository;
    }
    
    @Transactional(readOnly = true)
    public List<AuctionSummaryResponse> list(AuctionStatus status, Long organizerId) {
        List<Auction> auctions;
        if (status != null && organizerId != null) {
            auctions = auctionRepository.findByStatusAndOrganizerId(status, organizerId);
        } else if (status != null) {
            auctions = auctionRepository.findByStatus(status);
        } else if (organizerId != null) {
            auctions = auctionRepository.findByOrganizerId(organizerId);
        } else {
            auctions = auctionRepository.findAll();
        }
        return auctions.stream().map(this::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public AuctionDetailResponse getById(Long id) {
        Auction auction = findAuction(id);
        List<AuctionItem> items = auctionItemRepository.findByAuctionIdOrderByLotNumberAsc(id);
        List<Long> itemIds = items.stream().map(AuctionItem::getId).toList();
        Map<Long, List<BidSummaryResponse>> bidsByItem = itemIds.isEmpty()
                ? Map.of()
                : bidRepository.findByItemIdInOrderByPlacedAtAsc(itemIds).stream()
                        .collect(Collectors.groupingBy(
                                bid -> bid.getItem().getId(),
                                Collectors.mapping(
                                        bid -> new BidSummaryResponse(
                                                bid.getId(),
                                                bid.getBidderName(),
                                                bid.getBidderContact(),
                                                bid.getAmount(),
                                                bid.getPlacedAt()),
                                        Collectors.toList())));

        List<AuctionItemDetailResponse> itemDtos = items.stream()
                .map(item -> new AuctionItemDetailResponse(
                        item.getId(),
                        item.getLotNumber(),
                        item.getTitle(),
                        item.getDescription(),
                        item.getStartingPrice(),
                        item.getMinIncrement(),
                        item.getCurrentPrice(),
                        item.getWinnerName(),
                        item.getStatus(),
                        bidsByItem.getOrDefault(item.getId(), List.of())))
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
    public AuctionSummaryResponse create(CreateAuctionRequest request) {
        validateTimeRange(request.startTime(), request.endTime());
        User organizer = findActiveOrganizer(request.organizerId());

        Auction auction = new Auction();
        auction.setTitle(request.title().trim());
        auction.setDescription(request.description());
        auction.setCategory(request.category().trim());
        auction.setStartTime(request.startTime());
        auction.setEndTime(request.endTime());
        auction.setStatus(AuctionStatus.DRAFT);
        auction.setOrganizer(organizer);

        return toSummary(auctionRepository.save(auction));
    }

    @Transactional
    public AuctionSummaryResponse update(Long id, UpdateAuctionRequest request) {
        Auction auction = findAuction(id);
        if (auction.getStatus() == AuctionStatus.CLOSED || auction.getStatus() == AuctionStatus.CANCELLED) {
            throw new ConflictException("Finished or cancelled auction cannot be edited");
        }
        validateTimeRange(request.startTime(), request.endTime());

        if (!auction.getOrganizer().getId().equals(request.organizerId())) {
            auction.setOrganizer(findActiveOrganizer(request.organizerId()));
        }

        auction.setTitle(request.title().trim());
        auction.setDescription(request.description());
        auction.setCategory(request.category().trim());
        auction.setStartTime(request.startTime());
        auction.setEndTime(request.endTime());

        return toSummary(auctionRepository.save(auction));
    }

    @Transactional
    public AuctionSummaryResponse cancel(Long id) {
        Auction auction = findAuction(id);
        if (auction.getStatus() == AuctionStatus.CLOSED) {
            throw new ConflictException("Closed auction cannot be cancelled");
        }
        if (auction.getStatus() == AuctionStatus.CANCELLED) {
            throw new ConflictException("Auction is already cancelled");
        }
        auction.setStatus(AuctionStatus.CANCELLED);
        auction.setClosedAt(LocalDateTime.now());
        return toSummary(auctionRepository.save(auction));
    }

    @Transactional
    public void delete(Long id) {
        Auction auction = findAuction(id);
        if (auction.getStatus() != AuctionStatus.DRAFT) {
            throw new ConflictException("Only DRAFT auctions can be deleted");
        }
        if (bidRepository.existsByItemAuctionId(id)) {
            throw new ConflictException("Auction with existing bids cannot be deleted");
        }
        auctionRepository.delete(auction);
    }

    @Transactional(readOnly = true)
    public AdminStatsResponse stats() {
        List<Auction> closedAuctions = auctionRepository.findByStatus(AuctionStatus.CLOSED);
        List<Long> closedIds = closedAuctions.stream().map(Auction::getId).toList();

        List<AuctionItem> closedItems = closedIds.isEmpty()
                ? List.of()
                : auctionItemRepository.findByAuctionIdInOrderByLotNumberAsc(closedIds);

        List<AuctionItem> soldItemsList = closedItems.stream()
                .filter(item -> item.getStatus() == ItemStatus.SOLD)
                .toList();

        List<AuctionItem> unsoldItemsList = closedItems.stream()
                .filter(item -> item.getStatus() == ItemStatus.UNSOLD)
                .toList();

        long soldItemsCount = soldItemsList.size();
        long unsoldItemsCount = unsoldItemsList.size();
        BigDecimal totalRevenue = soldItemsList.stream()
                .map(AuctionItem::getCurrentPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<Long, Long> soldByOrganizer = soldItemsList.stream()
                .collect(Collectors.groupingBy(
                        item -> item.getAuction().getOrganizer().getId(),
                        Collectors.counting()));

        Map<Long, Long> unsoldByOrganizer = unsoldItemsList.stream()
                .collect(Collectors.groupingBy(
                        item -> item.getAuction().getOrganizer().getId(),
                        Collectors.counting()));

        Map<Long, BigDecimal> revenueByOrganizer = soldItemsList.stream()
                .collect(Collectors.groupingBy(
                        item -> item.getAuction().getOrganizer().getId(),
                        Collectors.reducing(BigDecimal.ZERO, AuctionItem::getCurrentPrice, BigDecimal::add)));

        List<OrganizerStatResponse> byOrganizer = userRepository.findByRole(Role.ORGANIZER).stream()
                .map(org -> new OrganizerStatResponse(
                        org.getId(),
                        org.getFullName(),
                        auctionRepository.countByOrganizerId(org.getId()),
                        auctionRepository.countByOrganizerIdAndStatus(org.getId(), AuctionStatus.CLOSED),
                        soldByOrganizer.getOrDefault(org.getId(), 0L),
                        unsoldByOrganizer.getOrDefault(org.getId(), 0L),
                        revenueByOrganizer.getOrDefault(org.getId(), BigDecimal.ZERO)))
                .toList();

        return new AdminStatsResponse(
                closedAuctions.size(),
                soldItemsCount,
                unsoldItemsCount,
                totalRevenue,
                byOrganizer);
    }

    private Auction findAuction(Long id) {
        return auctionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Auction not found"));
    }

    private User findActiveOrganizer(Long organizerId) {
        User user = userRepository.findById(organizerId)
                .filter(u -> u.getRole() == Role.ORGANIZER)
                .orElseThrow(() -> new NotFoundException("Organizer not found"));
        if (!user.isActive()) {
            throw new ConflictException("Organizer account is inactive");
        }
        return user;
    }

    private void validateTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        if (!endTime.isAfter(startTime)) {
            throw new ConflictException("End time must be after start time");
        }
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
}