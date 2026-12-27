package com.example.demo.controller;

import com.example.demo.dto.AuthDtos.AccountStatusRequest;
import com.example.demo.dto.AuthDtos.UserResponse;
import com.example.demo.dto.CatalogDtos.CategoryRequest;
import com.example.demo.dto.CatalogDtos.CategoryResponse;
import com.example.demo.dto.CatalogDtos.CategoryStatusRequest;
import com.example.demo.dto.CatalogDtos.ProductResponse;
import com.example.demo.dto.CatalogDtos.ProductSearchCriteria;
import com.example.demo.dto.CommonDtos.PageResponse;
import com.example.demo.dto.DashboardDtos.AdminDashboardResponse;
import com.example.demo.dto.OrderDtos.CommissionResponse;
import com.example.demo.dto.OrderDtos.OrderResponse;
import com.example.demo.dto.OrderDtos.SellerEarningResponse;
import com.example.demo.dto.SellerDtos.SellerRejectionRequest;
import com.example.demo.dto.SellerDtos.SellerResponse;
import com.example.demo.service.CategoryService;
import com.example.demo.service.CommissionService;
import com.example.demo.service.DashboardService;
import com.example.demo.service.OrderService;
import com.example.demo.service.ProductService;
import com.example.demo.service.SellerManagementService;
import com.example.demo.service.UserService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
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

// Note: users, sellers, and categories return Spring Page<T> directly (normalized on the frontend);
// products, orders, commissions, and earnings wrap results in PageResponse<T>.
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final DashboardService dashboardService;
    private final UserService userService;
    private final SellerManagementService sellerManagementService;
    private final CategoryService categoryService;
    private final ProductService productService;
    private final OrderService orderService;
    private final CommissionService commissionService;

    public AdminController(
            DashboardService dashboardService,
            UserService userService,
            SellerManagementService sellerManagementService,
            CategoryService categoryService,
            ProductService productService,
            OrderService orderService,
            CommissionService commissionService) {
        this.dashboardService = dashboardService;
        this.userService = userService;
        this.sellerManagementService = sellerManagementService;
        this.categoryService = categoryService;
        this.productService = productService;
        this.orderService = orderService;
        this.commissionService = commissionService;
    }

    @GetMapping("/dashboard")
    public AdminDashboardResponse getDashboard() {
        return dashboardService.getAdminDashboard();
    }

    @GetMapping("/users")
    public Page<UserResponse> getUsers(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return userService.getUsers(pageable);
    }

    @GetMapping("/users/{userId}")
    public UserResponse getUser(@PathVariable Long userId) {
        return userService.getUser(userId);
    }

    @PatchMapping("/users/{userId}/status")
    public UserResponse setAccountStatus(
            @AuthenticationPrincipal UserDetails admin,
            @PathVariable Long userId,
            @Valid @RequestBody AccountStatusRequest request) {
        return userService.setAccountActive(admin.getUsername(), userId, request.active());
    }

    @GetMapping("/sellers")
    public Page<SellerResponse> getSellers(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return sellerManagementService.getSellers(pageable);
    }

    @GetMapping("/sellers/{sellerId}")
    public SellerResponse getSeller(@PathVariable Long sellerId) {
        return sellerManagementService.getSeller(sellerId);
    }

    @PostMapping("/sellers/{sellerId}/approve")
    public SellerResponse approveSeller(@PathVariable Long sellerId) {
        return sellerManagementService.approveSeller(sellerId);
    }

    @PostMapping("/sellers/{sellerId}/reject")
    public SellerResponse rejectSeller(
            @PathVariable Long sellerId, @Valid @RequestBody SellerRejectionRequest request) {
        return sellerManagementService.rejectSeller(sellerId, request.reason());
    }

    @GetMapping("/categories")
    public Page<CategoryResponse> getCategories(
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return categoryService.getAllCategories(pageable);
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CategoryRequest request) {
        return categoryService.createCategory(request);
    }

    @PutMapping("/categories/{categoryId}")
    public CategoryResponse updateCategory(
            @PathVariable Long categoryId, @Valid @RequestBody CategoryRequest request) {
        return categoryService.updateCategory(categoryId, request);
    }

    @PatchMapping("/categories/{categoryId}/status")
    public CategoryResponse setCategoryActive(
            @PathVariable Long categoryId, @Valid @RequestBody CategoryStatusRequest request) {
        return categoryService.setCategoryActive(categoryId, request.active());
    }

    @DeleteMapping("/categories/{categoryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Long categoryId) {
        categoryService.deleteCategory(categoryId);
    }

    @GetMapping("/products")
    public PageResponse<ProductResponse> getProducts(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Long sellerId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.from(productService.getAllProducts(
                new ProductSearchCriteria(name, categoryId, minPrice, maxPrice, sellerId), pageable));
    }

    @GetMapping("/products/{productId}")
    public ProductResponse getProduct(@PathVariable Long productId) {
        return productService.getProduct(productId);
    }

    @PostMapping("/products/{productId}/reject")
    public ProductResponse rejectProduct(@PathVariable Long productId) {
        return productService.rejectProduct(productId);
    }

    @GetMapping("/orders")
    public PageResponse<OrderResponse> getAllOrders(Pageable pageable) {
        return orderService.getAllOrders(pageable);
    }

    @GetMapping("/commissions")
    public PageResponse<CommissionResponse> getCommissions(
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return commissionService.getCommissions(pageable);
    }

    @GetMapping("/seller-earnings")
    public PageResponse<SellerEarningResponse> getAllEarnings(Pageable pageable) {
        return commissionService.getAllEarnings(pageable);
    }
}
