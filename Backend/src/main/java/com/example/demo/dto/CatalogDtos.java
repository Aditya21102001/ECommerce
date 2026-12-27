package com.example.demo.dto;

import com.example.demo.entity.Enums.ProductStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record CategoryRequest(
            @NotBlank @Size(min = 2, max = 100) String name,
            @NotBlank
            @Size(min = 2, max = 120)
            @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*", message = "must be a lowercase URL slug")
            String slug,
            @Size(max = 500) String description,
            Long parentCategoryId) {
    }

    public record CategoryResponse(
            Long id,
            String name,
            String slug,
            String description,
            boolean active,
            Long parentCategoryId,
            String parentCategoryName,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public record CategoryStatusRequest(@NotNull Boolean active) {
    }

    public record ProductCategoryResponse(Long id, String name, String slug) {
    }

    public record ProductImageResponse(
            Long id, String imageUrl, String altText, int displayOrder, boolean primaryImage) {
    }

    public record ProductRequest(
            @NotBlank @Size(min = 2, max = 160) String name,
            @NotBlank @Size(max = 80) String sku,
            @Size(max = 4000) String description,
            @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
            @NotBlank @Pattern(regexp = "[A-Z]{3}", message = "must be a 3-letter uppercase currency code")
            String currency,
            @NotNull ProductStatus status,
            @NotEmpty @Size(max = 1) List<@NotNull Long> categoryIds,
            @PositiveOrZero int quantityOnHand,
            @Size(max = 1024) String imageUrl) {
    }

    public record ProductResponse(
            Long id,
            Long sellerId,
            String sellerName,
            String name,
            String sku,
            String description,
            BigDecimal price,
            String currency,
            ProductStatus status,
            int availableQuantity,
            List<ProductCategoryResponse> categories,
            List<ProductImageResponse> images,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public record ProductSearchCriteria(
            String name, Long categoryId, BigDecimal minPrice, BigDecimal maxPrice, Long sellerId) {
    }
}
