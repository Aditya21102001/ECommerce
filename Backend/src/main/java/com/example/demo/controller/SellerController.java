package com.example.demo.controller;

import com.example.demo.dto.CatalogDtos.ProductImageResponse;
import com.example.demo.dto.CatalogDtos.ProductRequest;
import com.example.demo.dto.CatalogDtos.ProductResponse;
import com.example.demo.dto.CatalogDtos.ProductSearchCriteria;
import com.example.demo.dto.CommonDtos.PageResponse;
import com.example.demo.dto.DashboardDtos.SellerDashboardResponse;
import com.example.demo.dto.OrderDtos.OrderResponse;
import com.example.demo.dto.OrderDtos.OrderStatusUpdateRequest;
import com.example.demo.dto.OrderDtos.SellerEarningResponse;
import com.example.demo.dto.SellerDtos.StoreRequest;
import com.example.demo.dto.SellerDtos.StoreResponse;
import com.example.demo.service.CommissionService;
import com.example.demo.service.DashboardService;
import com.example.demo.service.OrderService;
import com.example.demo.service.ProductService;
import com.example.demo.service.SellerManagementService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/seller/me")
@PreAuthorize("hasRole('SELLER')")
public class SellerController {

    private final DashboardService dashboardService;
    private final SellerManagementService sellerManagementService;
    private final ProductService productService;
    private final OrderService orderService;
    private final CommissionService commissionService;

    public SellerController(
            DashboardService dashboardService,
            SellerManagementService sellerManagementService,
            ProductService productService,
            OrderService orderService,
            CommissionService commissionService) {
        this.dashboardService = dashboardService;
        this.sellerManagementService = sellerManagementService;
        this.productService = productService;
        this.orderService = orderService;
        this.commissionService = commissionService;
    }

    @GetMapping("/dashboard")
    public SellerDashboardResponse getDashboard(@AuthenticationPrincipal UserDetails seller) {
        return dashboardService.getSellerDashboard(seller.getUsername());
    }

    @PostMapping("/store")
    @ResponseStatus(HttpStatus.CREATED)
    public StoreResponse createStore(
            @AuthenticationPrincipal UserDetails seller, @Valid @RequestBody StoreRequest request) {
        return sellerManagementService.createStore(seller.getUsername(), request);
    }

    @GetMapping("/store")
    public StoreResponse getOwnStore(@AuthenticationPrincipal UserDetails seller) {
        return sellerManagementService.getOwnStore(seller.getUsername());
    }

    @PutMapping("/store")
    public StoreResponse updateOwnStore(
            @AuthenticationPrincipal UserDetails seller, @Valid @RequestBody StoreRequest request) {
        return sellerManagementService.updateOwnStore(seller.getUsername(), request);
    }

    @GetMapping("/products")
    public PageResponse<ProductResponse> getOwnProducts(
            @AuthenticationPrincipal UserDetails seller,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.from(productService.getSellerProducts(
                seller.getUsername(), new ProductSearchCriteria(name, categoryId, minPrice, maxPrice, null), pageable));
    }

    @GetMapping("/products/{productId}")
    public ProductResponse getOwnProduct(
            @AuthenticationPrincipal UserDetails seller, @PathVariable Long productId) {
        return productService.getSellerProduct(seller.getUsername(), productId);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(
            @AuthenticationPrincipal UserDetails seller, @Valid @RequestBody ProductRequest request) {
        return productService.createProduct(seller.getUsername(), request);
    }

    @PutMapping("/products/{productId}")
    public ProductResponse updateProduct(
            @AuthenticationPrincipal UserDetails seller,
            @PathVariable Long productId,
            @Valid @RequestBody ProductRequest request) {
        return productService.updateProduct(seller.getUsername(), productId, request);
    }

    @DeleteMapping("/products/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(
            @AuthenticationPrincipal UserDetails seller, @PathVariable Long productId) {
        productService.deleteProduct(seller.getUsername(), productId);
    }

    @PostMapping(path = "/products/{productId}/images", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductImageResponse addProductImage(
            @AuthenticationPrincipal UserDetails seller,
            @PathVariable Long productId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String altText,
            @RequestParam(defaultValue = "0") int displayOrder,
            @RequestParam(defaultValue = "false") boolean primaryImage) {
        return productService.addProductImage(
                seller.getUsername(), productId, file, altText, displayOrder, primaryImage);
    }

    @GetMapping("/orders")
    public PageResponse<OrderResponse> getOrders(
            @AuthenticationPrincipal UserDetails seller,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return orderService.getSellerOrders(seller.getUsername(), pageable);
    }

    @GetMapping("/orders/{orderId}")
    public OrderResponse getOrder(
            @AuthenticationPrincipal UserDetails seller, @PathVariable Long orderId) {
        return orderService.getSellerOrder(seller.getUsername(), orderId);
    }

    @PatchMapping("/orders/{orderId}/status")
    public OrderResponse updateOrderStatus(
            @AuthenticationPrincipal UserDetails seller,
            @PathVariable Long orderId,
            @Valid @RequestBody OrderStatusUpdateRequest request) {
        return orderService.updateSellerOrderStatus(seller.getUsername(), orderId, request.status());
    }

    @PostMapping("/orders/{orderId}/cancel")
    public OrderResponse cancelOrder(
            @AuthenticationPrincipal UserDetails seller, @PathVariable Long orderId) {
        return orderService.cancelSellerOrder(seller.getUsername(), orderId);
    }

    @GetMapping("/earnings")
    public PageResponse<SellerEarningResponse> getEarnings(
            @AuthenticationPrincipal UserDetails seller,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return commissionService.getSellerEarnings(seller.getUsername(), pageable);
    }
}
