package com.auction.backend.repository;

import com.auction.backend.model.Bid;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BidRepository extends JpaRepository<Bid, Long> {

    List<Bid> findByItemIdOrderByPlacedAtAsc(Long itemId);

    List<Bid> findByItemIdInOrderByPlacedAtAsc(Collection<Long> itemIds);

    Optional<Bid> findTopByItemIdOrderByAmountDesc(Long itemId);

    boolean existsByItemAuctionId(Long auctionId);
}