package com.example.demo.dto;

import com.example.demo.entity.Enums.SellerStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class SellerDtos {

    private SellerDtos() {
    }

    public record SellerRejectionRequest(@NotBlank @Size(min = 3, max = 500) String reason) {
    }

    public record StoreRequest(
            @NotBlank @Size(min = 2, max = 120) String storeName,
            @NotBlank
            @Size(min = 2, max = 140)
            @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*", message = "must be a lowercase URL slug")
            String slug,
            @Size(max = 1000) String description,
            @Size(max = 30) String contactPhone) {
    }

    public record StoreResponse(
            Long id,
            String storeName,
            String slug,
            String description,
            String contactPhone,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public record SellerResponse(
            Long id,
            Long userId,
            String fullName,
            String email,
            String businessName,
            String legalBusinessName,
            String taxIdentifier,
            SellerStatus status,
            String rejectionReason,
            LocalDateTime reviewedAt,
            StoreResponse store) {
    }
}
