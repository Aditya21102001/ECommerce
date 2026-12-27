package com.example.demo.repo;

import com.example.demo.dto.CatalogDtos.ProductSearchCriteria;
import com.example.demo.entity.Category;
import com.example.demo.entity.Enums.ProductStatus;
import com.example.demo.entity.Enums.SellerStatus;
import com.example.demo.entity.Product;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    Optional<Product> findByIdAndStore_Seller_User_Email(Long id, String email);

    long countByStore_Seller_User_Email(String email);

    @Query("""
            select coalesce(sum(product.stockQuantity), 0)
            from Product product
            where product.store.seller.user.email = :sellerEmail
              and product.status = :status
            """)
    Long sumAvailableInventoryBySellerEmailAndProductStatus(
            @Param("sellerEmail") String sellerEmail, @Param("status") ProductStatus status);

    boolean existsByStore_Seller_IdAndSkuIgnoreCase(Long sellerId, String sku);

    boolean existsByStore_Seller_IdAndSkuIgnoreCaseAndIdNot(Long sellerId, String sku, Long id);

    static Specification<Product> matching(
            ProductSearchCriteria criteria, String sellerEmail, boolean activeOnly) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (activeOnly) {
                predicates.add(builder.equal(root.get("status"), ProductStatus.ACTIVE));
                predicates.add(builder.isTrue(root.get("store").get("seller").get("user").get("active")));
                predicates.add(builder.equal(root.get("store").get("seller").get("status"), SellerStatus.APPROVED));
            }
            if (criteria.name() != null && !criteria.name().isBlank()) {
                String search = criteria.name().trim()
                        .toLowerCase(Locale.ROOT)
                        .replace("\\", "\\\\")
                        .replace("%", "\\%")
                        .replace("_", "\\_");
                predicates.add(builder.like(builder.lower(root.get("name")), "%" + search + "%", '\\'));
            }
            if (criteria.categoryId() != null) {
                Join<Product, Category> categories = root.join("category", JoinType.INNER);
                predicates.add(builder.equal(categories.get("id"), criteria.categoryId()));
                if (activeOnly) predicates.add(builder.isTrue(categories.get("active")));
                query.distinct(true);
            }
            if (criteria.minPrice() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("price"), criteria.minPrice()));
            }
            if (criteria.maxPrice() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("price"), criteria.maxPrice()));
            }
            if (criteria.sellerId() != null) {
                predicates.add(builder.equal(root.get("store").get("seller").get("id"), criteria.sellerId()));
            }
            if (sellerEmail != null) {
                predicates.add(builder.equal(root.get("store").get("seller").get("user").get("email"), sellerEmail));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
