package com.example.demo.service;

import com.example.demo.dto.DashboardDtos.AdminDashboardResponse;
import com.example.demo.dto.CommonDtos.CurrencyAmountResponse;
import com.example.demo.dto.DashboardDtos.CustomerDashboardResponse;
import com.example.demo.dto.DashboardDtos.SellerDashboardResponse;
import com.example.demo.entity.Enums.OrderStatus;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private static final int RECENT_ITEM_LIMIT = 5;
    private static final int MONTHS_TO_REPORT = 12;
    private static final List<OrderStatus> SELLER_PENDING_STATUSES =
            List.of(OrderStatus.PLACED, OrderStatus.CONFIRMED);
    private static final List<OrderStatus> EXCLUDED_PURCHASE_STATUSES =
            List.of(OrderStatus.CANCELLED);

    private final UserService userService;
    private final SellerManagementService sellerManagementService;
    private final ProductService productService;
    private final OrderService orderService;
    private final CommissionService commissionService;

    public DashboardService(
            UserService userService,
            SellerManagementService sellerManagementService,
            ProductService productService,
            OrderService orderService,
            CommissionService commissionService) {
        this.userService = userService;
        this.sellerManagementService = sellerManagementService;
        this.productService = productService;
        this.orderService = orderService;
        this.commissionService = commissionService;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getAdminDashboard() {
        return new AdminDashboardResponse(
                userService.countUsers(),
                sellerManagementService.countSellers(),
                sellerManagementService.countPendingSellers(),
                productService.countProducts(),
                orderService.countCheckoutOrders(),
                commissionService.getTotalSales(),
                commissionService.getTotalCommissions(),
                orderService.getCheckoutOrderStatusStatistics());
    }

    @Transactional(readOnly = true)
    public SellerDashboardResponse getSellerDashboard(String sellerEmail) {
        sellerManagementService.requireApprovedActiveSeller(sellerEmail);
        List<CurrencyAmountResponse> totalSales = commissionService.getSellerGrossSales(sellerEmail);

        return new SellerDashboardResponse(
                productService.countSellerProducts(sellerEmail),
                totalSales,
                orderService.countSellerOrders(sellerEmail),
                orderService.countSellerPendingOrders(sellerEmail, SELLER_PENDING_STATUSES),
                productService.sumSellerAvailableStock(sellerEmail),
                commissionService.getSellerNetSales(sellerEmail),
                commissionService.getSellerAvailableNetSales(sellerEmail),
                commissionService.getSellerMonthlySales(sellerEmail, totalSales, MONTHS_TO_REPORT));
    }

    @Transactional(readOnly = true)
    public CustomerDashboardResponse getCustomerDashboard(String customerEmail) {
        return new CustomerDashboardResponse(
                orderService.countCustomerOrders(customerEmail),
                orderService.getRecentCustomerOrders(customerEmail, RECENT_ITEM_LIMIT),
                orderService.getRecentCustomerPurchases(
                        customerEmail, EXCLUDED_PURCHASE_STATUSES, RECENT_ITEM_LIMIT));
    }
}
