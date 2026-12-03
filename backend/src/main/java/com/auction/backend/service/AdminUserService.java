package com.auction.backend.service;

import com.auction.backend.dto.CreateOrganizerRequest;
import com.auction.backend.dto.OrganizerResponse;
import com.auction.backend.exception.ConflictException;
import com.auction.backend.exception.NotFoundException;
import com.auction.backend.model.AuctionStatus;
import com.auction.backend.model.Role;
import com.auction.backend.model.User;
import com.auction.backend.repository.AuctionRepository;
import com.auction.backend.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final AuctionRepository auctionRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUserService(
            UserRepository userRepository,
            AuctionRepository auctionRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.auctionRepository = auctionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<OrganizerResponse> list() {
        return userRepository.findByRole(Role.ORGANIZER).stream()
                .map(this::toResponse)
                .toList();
    }

    public OrganizerResponse create(CreateOrganizerRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ConflictException("Email is already in use");
        }
        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(Role.ORGANIZER);
        user.setActive(true);
        return toResponse(userRepository.save(user));
    }

    public OrganizerResponse updateStatus(Long id, boolean active) {
        User user = userRepository.findById(id)
                .filter(found -> found.getRole() == Role.ORGANIZER)
                .orElseThrow(() -> new NotFoundException("Organizer not found"));
        if (!active && auctionRepository.existsByOrganizerIdAndStatusIn(
                id, List.of(AuctionStatus.DRAFT, AuctionStatus.ACTIVE))) {
            throw new ConflictException("Organizer still has a draft or active auction");
        }
        user.setActive(active);
        return toResponse(userRepository.save(user));
    }

    private OrganizerResponse toResponse(User user) {
        return new OrganizerResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.isActive(),
                auctionRepository.countByOrganizerIdAndStatus(user.getId(), AuctionStatus.ACTIVE),
                auctionRepository.countByOrganizerIdAndStatus(user.getId(), AuctionStatus.CLOSED));
    }
}
