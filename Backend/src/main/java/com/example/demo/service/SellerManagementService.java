package com.example.demo.service;

import com.example.demo.exception.ApiException;
import com.example.demo.dto.SellerDtos.SellerResponse;
import com.example.demo.dto.SellerDtos.StoreRequest;
import com.example.demo.dto.SellerDtos.StoreResponse;
import com.example.demo.entity.AppUser;
import com.example.demo.entity.Seller;
import com.example.demo.entity.Enums.SellerStatus;
import com.example.demo.entity.Store;
import com.example.demo.repo.SellerRepository;
import com.example.demo.repo.StoreRepository;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SellerManagementService {

    private final SellerRepository sellerRepository;
    private final StoreRepository storeRepository;

    public SellerManagementService(SellerRepository sellerRepository, StoreRepository storeRepository) {
        this.sellerRepository = sellerRepository;
        this.storeRepository = storeRepository;
    }

    @Transactional(readOnly = true)
    public Page<SellerResponse> getSellers(Pageable pageable) {
        return sellerRepository.findAll(pageable).map(this::toSellerResponse);
    }

    @Transactional(readOnly = true)
    public SellerResponse getSeller(Long sellerId) {
        return toSellerResponse(requireSeller(sellerId));
    }

    @Transactional
    public SellerResponse approveSeller(Long sellerId) {
        Seller seller = requirePendingSeller(sellerId);
        seller.setStatus(SellerStatus.APPROVED);
        seller.setRejectionReason(null);
        seller.setReviewedAt(LocalDateTime.now());
        return toSellerResponse(sellerRepository.save(seller));
    }

    @Transactional
    public SellerResponse rejectSeller(Long sellerId, String reason) {
        Seller seller = requirePendingSeller(sellerId);
        seller.setStatus(SellerStatus.REJECTED);
        seller.setRejectionReason(reason.trim());
        seller.setReviewedAt(LocalDateTime.now());
        return toSellerResponse(sellerRepository.save(seller));
    }

    @Transactional
    public StoreResponse createStore(String sellerEmail, StoreRequest request) {
        Seller seller = requireApprovedActiveSeller(sellerEmail);
        if (storeRepository.existsBySeller_Id(seller.getId())) {
            throw ApiException.conflict("This seller already has a store");
        }
        if (storeRepository.existsBySlug(request.slug())) {
            throw ApiException.conflict("This store URL is already in use");
        }

        Store store = new Store();
        store.setSeller(seller);
        applyStoreRequest(store, request);
        return toStoreResponse(storeRepository.save(store));
    }

    @Transactional(readOnly = true)
    public StoreResponse getOwnStore(String sellerEmail) {
        requireApprovedActiveSeller(sellerEmail);
        Store store = storeRepository.findBySeller_User_Email(sellerEmail)
                .orElseThrow(() -> ApiException.notFound("Store"));
        return toStoreResponse(store);
    }

    @Transactional
    public StoreResponse updateOwnStore(String sellerEmail, StoreRequest request) {
        Seller seller = requireApprovedActiveSeller(sellerEmail);
        Store store = storeRepository.findBySeller_User_Email(sellerEmail)
                .orElseThrow(() -> ApiException.notFound("Store"));
        if (!store.getSlug().equals(request.slug())
                && storeRepository.existsBySlugAndSeller_IdNot(request.slug(), seller.getId())) {
            throw ApiException.conflict("This store URL is already in use");
        }

        applyStoreRequest(store, request);
        return toStoreResponse(storeRepository.save(store));
    }

    @Transactional
    public Seller createPendingSeller(
            AppUser user, String businessName, String legalBusinessName, String taxIdentifier) {
        Seller seller = new Seller();
        seller.setUser(user);
        seller.setBusinessName(businessName);
        seller.setLegalBusinessName(legalBusinessName);
        seller.setTaxIdentifier(taxIdentifier);
        seller.setStatus(SellerStatus.PENDING);
        return sellerRepository.save(seller);
    }

    @Transactional(readOnly = true)
    public long countSellers() {
        return sellerRepository.count();
    }

    @Transactional(readOnly = true)
    public long countPendingSellers() {
        return sellerRepository.countByStatus(SellerStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public Seller requireApprovedActiveSeller(String email) {
        Seller seller = sellerRepository.findByUser_Email(email)
                .orElseThrow(() -> ApiException.notFound("Seller"));
        if (!seller.getUser().isActive() || seller.getStatus() != SellerStatus.APPROVED) {
            throw new AccessDeniedException("An active, approved seller account is required");
        }
        return seller;
    }

    private Seller requireSeller(Long sellerId) {
        return sellerRepository.findById(sellerId)
                .orElseThrow(() -> ApiException.notFound("Seller"));
    }

    private Seller requirePendingSeller(Long sellerId) {
        Seller seller = requireSeller(sellerId);
        if (seller.getStatus() != SellerStatus.PENDING) {
            throw ApiException.conflict("Only pending seller applications can be approved or rejected");
        }
        return seller;
    }

    private void applyStoreRequest(Store store, StoreRequest request) {
        store.setStoreName(request.storeName().trim());
        store.setSlug(request.slug());
        store.setDescription(request.description() == null ? null : request.description().trim());
        store.setContactPhone(request.contactPhone() == null ? null : request.contactPhone().trim());
    }

    private SellerResponse toSellerResponse(Seller seller) {
        return new SellerResponse(
                seller.getId(),
                seller.getUser().getId(),
                seller.getUser().getFullName(),
                seller.getUser().getEmail(),
                seller.getBusinessName(),
                seller.getLegalBusinessName(),
                seller.getTaxIdentifier(),
                seller.getStatus(),
                seller.getRejectionReason(),
                seller.getReviewedAt(),
                seller.getStore() == null ? null : toStoreResponse(seller.getStore()));
    }

    private StoreResponse toStoreResponse(Store store) {
        return new StoreResponse(
                store.getId(),
                store.getStoreName(),
                store.getSlug(),
                store.getDescription(),
                store.getContactPhone(),
                store.getCreatedAt(),
                store.getUpdatedAt());
    }
}
