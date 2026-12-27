package com.example.demo.dto;

import com.example.demo.dto.CommonDtos.CurrencyAmountResponse;
import com.example.demo.entity.Enums.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record OrderStatusStatisticResponse(OrderStatus status, long orderCount) {
    }

    public record MonthlySalesStatisticResponse(
            String month, String currency, BigDecimal totalSales, long orderCount) {
    }

    public record CustomerRecentOrderResponse(
            Long orderId, OrderStatus status, BigDecimal totalAmount, String currency, LocalDateTime createdAt) {
    }

    public record CustomerRecentPurchaseResponse(
            Long orderItemId,
            Long orderId,
            Long productId,
            String productName,
            int quantity,
            BigDecimal unitPrice,
            String currency,
            OrderStatus orderStatus,
            LocalDateTime purchasedAt) {
    }

    public record AdminDashboardResponse(
            long totalUsers,
            long totalSellers,
            long pendingSellerApplications,
            long totalProducts,
            long totalOrders,
            List<CurrencyAmountResponse> netSalesByCurrency,
            List<CurrencyAmountResponse> platformCommissionByCurrency,
            List<OrderStatusStatisticResponse> orderStatistics) {
    }

    public record SellerDashboardResponse(
            long totalProducts,
            List<CurrencyAmountResponse> totalSalesByCurrency,
            long totalOrders,
            long pendingOrders,
            long availableInventory,
            List<CurrencyAmountResponse> totalEarningsByCurrency,
            List<CurrencyAmountResponse> availableEarningsByCurrency,
            List<MonthlySalesStatisticResponse> monthlySales) {
    }

    public record CustomerDashboardResponse(
            long totalOrders,
            List<CustomerRecentOrderResponse> recentOrders,
            List<CustomerRecentPurchaseResponse> recentPurchases) {
    }
}
