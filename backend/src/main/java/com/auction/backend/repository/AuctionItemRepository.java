package com.auction.backend.repository;

import com.auction.backend.model.AuctionItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface AuctionItemRepository extends JpaRepository<AuctionItem, Long> {

    List<AuctionItem> findByAuctionIdOrderByLotNumberAsc(Long auctionId);

    List<AuctionItem> findByAuctionIdInOrderByLotNumberAsc(Collection<Long> auctionIds);

    boolean existsByAuctionId(Long auctionId);
}