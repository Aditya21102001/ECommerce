package com.example.demo.dto;

import com.example.demo.entity.Enums.CommissionStatus;
import com.example.demo.entity.Enums.OrderStatus;
import com.example.demo.entity.Enums.OrderType;
import com.example.demo.entity.Enums.PaymentMethod;
import com.example.demo.entity.Enums.PaymentStatus;
import com.example.demo.entity.Enums.SellerEarningStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record AddToCartRequest(@NotNull Long productId, @Positive int quantity) {
    }

    public record UpdateCartQuantityRequest(@Positive int quantity) {
    }

    public record CartCurrencyTotal(String currency, BigDecimal subtotal, BigDecimal total) {
    }

    public record CartItemResponse(
            Long itemId,
            Long productId,
            String productName,
            String sku,
            Long sellerId,
            String sellerName,
            int quantity,
            BigDecimal unitPrice,
            String currency,
            BigDecimal lineSubtotal,
            int availableQuantity,
            boolean available) {
    }

    public record CartResponse(
            Long cartId,
            List<CartItemResponse> items,
            List<CartCurrencyTotal> totals,
            boolean allItemsAvailable) {
    }

    public record OrderItemResponse(
            Long id,
            Long productId,
            String productName,
            String productSku,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal lineTotal) {
    }

    public record ShippingAddressResponse(
            String recipientName,
            String phone,
            String addressLine1,
            String addressLine2,
            String city,
            String region,
            String postalCode,
            String country) {
    }

    public record OrderResponse(
            Long id,
            OrderType type,
            Long parentOrderId,
            Long sellerId,
            String sellerName,
            OrderStatus status,
            PaymentMethod paymentMethod,
            PaymentStatus paymentStatus,
            BigDecimal totalAmount,
            String currency,
            List<OrderItemResponse> items,
            List<OrderResponse> sellerOrders,
            ShippingAddressResponse shippingAddress,
            LocalDateTime createdAt) {
    }

    public record OrderStatusUpdateRequest(
            @NotNull(message = "Order status is required") OrderStatus status) {
    }

    public record CommissionResponse(
            Long id,
            Long sellerOrderId,
            Long orderItemId,
            Long sellerId,
            String sellerName,
            BigDecimal ratePercentage,
            BigDecimal amount,
            String currency,
            CommissionStatus status,
            LocalDateTime createdAt) {
    }

    public record SellerEarningResponse(
            Long id,
            Long sellerOrderId,
            Long orderItemId,
            Long sellerId,
            BigDecimal grossAmount,
            BigDecimal commissionAmount,
            BigDecimal netAmount,
            String currency,
            SellerEarningStatus status,
            LocalDateTime createdAt) {
    }
}
