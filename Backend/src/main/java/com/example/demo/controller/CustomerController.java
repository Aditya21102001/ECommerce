package com.example.demo.controller;

import com.example.demo.dto.CommonDtos.PageResponse;
import com.example.demo.dto.DashboardDtos.CustomerDashboardResponse;
import com.example.demo.dto.OrderDtos.AddToCartRequest;
import com.example.demo.dto.OrderDtos.CartResponse;
import com.example.demo.dto.OrderDtos.OrderResponse;
import com.example.demo.dto.OrderDtos.UpdateCartQuantityRequest;
import com.example.demo.service.CartService;
import com.example.demo.service.DashboardService;
import com.example.demo.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customer/me")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerController {

    private final DashboardService dashboardService;
    private final CartService cartService;
    private final OrderService orderService;

    public CustomerController(
            DashboardService dashboardService, CartService cartService, OrderService orderService) {
        this.dashboardService = dashboardService;
        this.cartService = cartService;
        this.orderService = orderService;
    }

    @GetMapping("/dashboard")
    public CustomerDashboardResponse getDashboard(@AuthenticationPrincipal UserDetails customer) {
        return dashboardService.getCustomerDashboard(customer.getUsername());
    }

    @GetMapping("/cart")
    public CartResponse getCart(@AuthenticationPrincipal UserDetails customer) {
        return cartService.getCart(customer.getUsername());
    }

    @PostMapping("/cart/items")
    @ResponseStatus(HttpStatus.CREATED)
    public CartResponse addItem(
            @AuthenticationPrincipal UserDetails customer,
            @Valid @RequestBody AddToCartRequest request) {
        return cartService.addItem(customer.getUsername(), request.productId(), request.quantity());
    }

    @PatchMapping("/cart/items/{itemId}")
    public CartResponse updateItemQuantity(
            @AuthenticationPrincipal UserDetails customer,
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateCartQuantityRequest request) {
        return cartService.updateItemQuantity(customer.getUsername(), itemId, request.quantity());
    }

    @DeleteMapping("/cart/items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(@AuthenticationPrincipal UserDetails customer, @PathVariable Long itemId) {
        cartService.removeItem(customer.getUsername(), itemId);
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(@AuthenticationPrincipal UserDetails customer) {
        return orderService.checkout(customer.getUsername());
    }

    @GetMapping("/orders")
    public PageResponse<OrderResponse> getOrders(
            @AuthenticationPrincipal UserDetails customer,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return orderService.getCustomerOrders(customer.getUsername(), pageable);
    }

    @GetMapping("/orders/{orderId}")
    public OrderResponse getOrder(
            @AuthenticationPrincipal UserDetails customer, @PathVariable Long orderId) {
        return orderService.getCustomerOrder(customer.getUsername(), orderId);
    }

    @PostMapping("/orders/{orderId}/cancel")
    public OrderResponse cancelOrder(
            @AuthenticationPrincipal UserDetails customer, @PathVariable Long orderId) {
        return orderService.cancelCustomerOrder(customer.getUsername(), orderId);
    }
}
