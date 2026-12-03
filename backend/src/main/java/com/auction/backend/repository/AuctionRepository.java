package com.auction.backend.repository;

import com.auction.backend.model.Auction;
import com.auction.backend.model.AuctionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface AuctionRepository extends JpaRepository<Auction, Long> {

    List<Auction> findByOrganizerId(Long organizerId);

    List<Auction> findByStatus(AuctionStatus status);

    List<Auction> findByOrganizerIdAndStatus(Long organizerId, AuctionStatus status);

    List<Auction> findByStatusAndOrganizerId(AuctionStatus status, Long organizerId);

    boolean existsByOrganizerIdAndStatusIn(Long organizerId, Collection<AuctionStatus> statuses);

    long countByOrganizerIdAndStatus(Long organizerId, AuctionStatus status);

    long countByOrganizerId(Long organizerId);
}