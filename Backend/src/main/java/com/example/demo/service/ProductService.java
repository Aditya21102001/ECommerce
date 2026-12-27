package com.example.demo.service;

import com.example.demo.dto.CatalogDtos.ProductCategoryResponse;
import com.example.demo.dto.CatalogDtos.ProductImageResponse;
import com.example.demo.dto.CatalogDtos.ProductRequest;
import com.example.demo.dto.CatalogDtos.ProductResponse;
import com.example.demo.dto.CatalogDtos.ProductSearchCriteria;
import com.example.demo.entity.Category;
import com.example.demo.entity.Enums.ProductStatus;
import com.example.demo.entity.Enums.SellerStatus;
import com.example.demo.entity.Product;
import com.example.demo.entity.Seller;
import com.example.demo.exception.ApiException;
import com.example.demo.repo.ProductRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProductService {

    private static final long MAX_IMAGE_SIZE_BYTES = 5L * 1024 * 1024;

    private final ProductRepository productRepository;
    private final EntityManager entityManager;
    private final CategoryService categoryService;
    private final SellerManagementService sellerManagementService;
    private final Path storageRoot;

    public ProductService(
            ProductRepository productRepository,
            EntityManager entityManager,
            CategoryService categoryService,
            SellerManagementService sellerManagementService,
            @Value("${shopsphere.storage.product-images-dir:uploads/product-images}") String storageDirectory) {
        this.productRepository = productRepository;
        this.entityManager = entityManager;
        this.categoryService = categoryService;
        this.sellerManagementService = sellerManagementService;
        this.storageRoot = Path.of(storageDirectory).toAbsolutePath().normalize();
        try {
            Files.createDirectories(storageRoot);
        } catch (IOException exception) {
            throw ApiException.imageStorageFailed(exception);
        }
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getSellerProducts(
            String sellerEmail, ProductSearchCriteria criteria, Pageable pageable) {
        sellerManagementService.requireApprovedActiveSeller(sellerEmail);
        validatePriceRange(criteria);
        return productRepository.findAll(ProductRepository.matching(criteria, sellerEmail, false), pageable)
                .map(product -> toResponse(product, false));
    }

    @Transactional(readOnly = true)
    public ProductResponse getSellerProduct(String sellerEmail, Long productId) {
        sellerManagementService.requireApprovedActiveSeller(sellerEmail);
        return toResponse(requireOwnedProduct(sellerEmail, productId), false);
    }

    @Transactional
    public ProductResponse createProduct(String sellerEmail, ProductRequest request) {
        Seller seller = sellerManagementService.requireApprovedActiveSeller(sellerEmail);
        if (seller.getStore() == null) throw ApiException.notFound("Store");
        ensureSellerMaySetStatus(request.status());
        String sku = normalizeSku(request.sku());
        ensureSkuAvailable(seller.getId(), sku, null);

        Product product = new Product();
        product.setStore(seller.getStore());
        applyRequest(product, request, sku);
        return toResponse(productRepository.save(product), false);
    }

    @Transactional
    public ProductResponse updateProduct(String sellerEmail, Long productId, ProductRequest request) {
        Seller seller = sellerManagementService.requireApprovedActiveSeller(sellerEmail);
        Product product = requireEditableProduct(sellerEmail, productId);
        ensureSellerMaySetStatus(request.status());
        String sku = normalizeSku(request.sku());
        ensureSkuAvailable(seller.getId(), sku, productId);

        applyRequest(product, request, sku);
        return toResponse(productRepository.save(product), false);
    }

    @Transactional
    public void deleteProduct(String sellerEmail, Long productId) {
        sellerManagementService.requireApprovedActiveSeller(sellerEmail);
        Product product = requireEditableProduct(sellerEmail, productId);
        // Soft-delete so historical order_items keep their foreign key intact.
        product.setStatus(ProductStatus.INACTIVE);
        productRepository.save(product);
    }

    @Transactional
    public ProductImageResponse addProductImage(
            String sellerEmail, Long productId, MultipartFile file,
            String altText, int displayOrder, boolean primaryImage) {
        sellerManagementService.requireApprovedActiveSeller(sellerEmail);
        Product product = requireEditableProduct(sellerEmail, productId);
        if (displayOrder < 0 || (altText != null && altText.length() > 200)) {
            throw ApiException.badRequest("Image order must be non-negative and alt text at most 200 characters");
        }
        String imageUrl = storeImage(file);
        product.setImageUrl(imageUrl);
        return new ProductImageResponse(productId, imageUrl, altText, 0, true);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getActiveProducts(ProductSearchCriteria criteria, Pageable pageable) {
        validatePriceRange(criteria);
        return productRepository.findAll(ProductRepository.matching(criteria, null, true), pageable)
                .map(product -> toResponse(product, true));
    }

    @Transactional(readOnly = true)
    public ProductResponse getActiveProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .filter(this::isPurchasable)
                .orElseThrow(() -> ApiException.notFound("Product"));
        return toResponse(product, true);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getAllProducts(ProductSearchCriteria criteria, Pageable pageable) {
        validatePriceRange(criteria);
        return productRepository.findAll(ProductRepository.matching(criteria, null, false), pageable)
                .map(product -> toResponse(product, false));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long productId) {
        return toResponse(productRepository.findById(productId)
                .orElseThrow(() -> ApiException.notFound("Product")), false);
    }

    @Transactional
    public ProductResponse rejectProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> ApiException.notFound("Product"));
        product.setStatus(ProductStatus.REJECTED);
        return toResponse(product, false);
    }

    @Transactional(readOnly = true)
    public Product requirePurchasableProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> ApiException.notFound("Product"));
        ensurePurchasable(product);
        return product;
    }

    public boolean isPurchasable(Product product) {
        return product.getStatus() == ProductStatus.ACTIVE
                && product.getSeller().getUser().isActive()
                && product.getSeller().getStatus() == SellerStatus.APPROVED;
    }

    public void ensurePurchasable(Product product) {
        if (!isPurchasable(product)) throw ApiException.productUnavailable();
    }

    // Re-read committed stock under a row lock because CartItem may already have cached an older Product instance.
    @Transactional
    public Product lockAndDecrementStock(Product product, int quantity) {
        entityManager.refresh(product, LockModeType.PESSIMISTIC_WRITE);
        product.setStockQuantity(product.getStockQuantity() - quantity);
        return product;
    }

    @Transactional
    public Product lockAndRestoreStock(Product product, int quantity) {
        entityManager.refresh(product, LockModeType.PESSIMISTIC_WRITE);
        product.setStockQuantity(Math.addExact(product.getStockQuantity(), quantity));
        return product;
    }

    @Transactional(readOnly = true)
    public long countProducts() {
        return productRepository.count();
    }

    @Transactional(readOnly = true)
    public long countSellerProducts(String sellerEmail) {
        return productRepository.countByStore_Seller_User_Email(sellerEmail);
    }

    @Transactional(readOnly = true)
    public Long sumSellerAvailableStock(String sellerEmail) {
        return productRepository.sumAvailableInventoryBySellerEmailAndProductStatus(
                sellerEmail, ProductStatus.ACTIVE);
    }

    private Product requireOwnedProduct(String sellerEmail, Long productId) {
        return productRepository.findByIdAndStore_Seller_User_Email(productId, sellerEmail)
                .orElseThrow(() -> ApiException.notFound("Product"));
    }

    private Product requireEditableProduct(String sellerEmail, Long productId) {
        Product product = requireOwnedProduct(sellerEmail, productId);
        if (product.getStatus() == ProductStatus.REJECTED) {
            throw new AccessDeniedException("Product rejected by admin");
        }
        return product;
    }

    private void ensureSellerMaySetStatus(ProductStatus status) {
        if (status == ProductStatus.REJECTED) {
            throw ApiException.badRequest("Sellers may create or update products as DRAFT, ACTIVE, or INACTIVE only");
        }
    }

    private void ensureSkuAvailable(Long sellerId, String sku, Long productId) {
        boolean exists = productId == null
                ? productRepository.existsByStore_Seller_IdAndSkuIgnoreCase(sellerId, sku)
                : productRepository.existsByStore_Seller_IdAndSkuIgnoreCaseAndIdNot(sellerId, sku, productId);
        if (exists) throw ApiException.conflict("A product with this SKU already exists for the seller");
    }

    private void applyRequest(Product product, ProductRequest request, String sku) {
        product.setName(request.name().trim());
        product.setSku(sku);
        product.setDescription(request.description() == null || request.description().isBlank()
                ? null : request.description().trim());
        product.setPrice(request.price());
        product.setCurrency(request.currency());
        product.setStatus(request.status());
        product.setCategory(categoryService.requireActiveCategory(request.categoryIds().get(0)));
        product.setStockQuantity(request.quantityOnHand());
        if (request.imageUrl() != null) product.setImageUrl(request.imageUrl());
    }

    private String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) throw ApiException.badRequest("An image file is required");
        if (file.getSize() > MAX_IMAGE_SIZE_BYTES) throw ApiException.badRequest("Product images must not exceed 5 MB");
        try {
            byte[] content = file.getBytes();
            // Validate file magic bytes rather than trusting the uploaded extension or Content-Type header.
            String fileName = UUID.randomUUID() + detectExtension(content);
            Path destination = storageRoot.resolve(fileName).normalize();
            // Guard against path traversal before writing to disk.
            if (!destination.getParent().equals(storageRoot)) throw ApiException.imageStorageFailed();
            Files.write(destination, content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            return "/media/product-images/" + fileName;
        } catch (IOException exception) {
            throw ApiException.imageStorageFailed(exception);
        }
    }

    private String detectExtension(byte[] content) {
        if (startsWith(content, 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)) return ".png";
        if (startsWith(content, 0xff, 0xd8, 0xff)) return ".jpg";
        if (startsWith(content, 0x47, 0x49, 0x46, 0x38, 0x37, 0x61)
                || startsWith(content, 0x47, 0x49, 0x46, 0x38, 0x39, 0x61)) return ".gif";
        if (content.length >= 12 && startsWith(content, 0x52, 0x49, 0x46, 0x46)
                && content[8] == 'W' && content[9] == 'E' && content[10] == 'B' && content[11] == 'P') return ".webp";
        throw ApiException.badRequest("Only JPEG, PNG, GIF, and WebP images are supported");
    }

    private boolean startsWith(byte[] content, int... signature) {
        if (content.length < signature.length) return false;
        for (int i = 0; i < signature.length; i++) {
            if ((content[i] & 0xff) != signature[i]) return false;
        }
        return true;
    }

    private String normalizeSku(String sku) {
        return sku.trim().toUpperCase(Locale.ROOT);
    }

    private void validatePriceRange(ProductSearchCriteria criteria) {
        if (criteria.minPrice() != null && criteria.maxPrice() != null
                && criteria.minPrice().compareTo(criteria.maxPrice()) > 0) {
            throw ApiException.badRequest("Minimum price cannot be greater than maximum price");
        }
    }

    private ProductResponse toResponse(Product product, boolean publicView) {
        Category category = product.getCategory();
        List<ProductCategoryResponse> categories = publicView && !category.isActive() ? List.of()
                : List.of(new ProductCategoryResponse(category.getId(), category.getName(), category.getSlug()));
        List<ProductImageResponse> images = product.getImageUrl() == null ? List.of()
                : List.of(new ProductImageResponse(product.getId(), product.getImageUrl(), null, 0, true));
        return new ProductResponse(
                product.getId(), product.getSeller().getId(), product.getSeller().getBusinessName(),
                product.getName(), product.getSku(), product.getDescription(), product.getPrice(),
                product.getCurrency(), product.getStatus(), product.getStockQuantity(),
                categories, images, product.getCreatedAt(), product.getUpdatedAt());
    }
}
