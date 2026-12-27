package com.example.demo.service;

import com.example.demo.exception.ApiException;
import com.example.demo.dto.DashboardDtos.CustomerRecentOrderResponse;
import com.example.demo.dto.DashboardDtos.CustomerRecentPurchaseResponse;
import com.example.demo.dto.DashboardDtos.OrderStatusStatisticResponse;
import com.example.demo.entity.AppUser;
import com.example.demo.entity.Cart;
import com.example.demo.entity.CartItem;
import com.example.demo.entity.Product;
import com.example.demo.dto.CommonDtos.PageResponse;
import com.example.demo.dto.OrderDtos.OrderItemResponse;
import com.example.demo.dto.OrderDtos.OrderResponse;
import com.example.demo.dto.OrderDtos.ShippingAddressResponse;
import com.example.demo.entity.Order;
import com.example.demo.entity.OrderItem;
import com.example.demo.entity.Enums.OrderStatus;
import com.example.demo.entity.Enums.OrderType;
import com.example.demo.repo.OrderItemRepository;
import com.example.demo.repo.OrderRepository;
import com.example.demo.repo.OrderRepository.OrderStatusCountProjection;
import com.example.demo.entity.Enums.PaymentStatus;
import com.example.demo.entity.Seller;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final EntityManager entityManager;
    private final UserService userService;
    private final SellerManagementService sellerManagementService;
    private final CartService cartService;
    private final ProductService productService;
    private final CommissionService commissionService;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            EntityManager entityManager,
            UserService userService,
            SellerManagementService sellerManagementService,
            CartService cartService,
            ProductService productService,
            CommissionService commissionService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.entityManager = entityManager;
        this.userService = userService;
        this.sellerManagementService = sellerManagementService;
        this.cartService = cartService;
        this.productService = productService;
        this.commissionService = commissionService;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponse checkout(String customerEmail) {
        AppUser customer = userService.requireByEmail(customerEmail, "Customer");
        Cart cart = cartService.lockCartForCheckout(customerEmail);
        List<CartItem> cartItems = cartService.getCartItems(cart.getId());
        if (cartItems.isEmpty()) {
            throw ApiException.conflict("Cart is empty");
        }
        if (!customer.hasDeliveryAddress()) {
            throw ApiException.conflict("Save a complete delivery address in your profile before checkout");
        }

        // Lock products in ascending ID order so concurrent checkouts with overlapping items can't deadlock.
        cartItems.sort(Comparator.comparing(item -> item.getProduct().getId()));
        for (CartItem item : cartItems) {
            productService.lockAndDecrementStock(item.getProduct(), item.getQuantity());
        }
        String currency = validateCheckoutItems(cartItems);
        BigDecimal grandTotal = cartItems.stream()
                .map(item -> lineTotal(item.getProduct(), item.getQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order checkout = createOrder(customer, OrderType.CHECKOUT, null, null, grandTotal, currency);
        checkout = orderRepository.saveAndFlush(checkout);

        Map<Long, List<CartItem>> itemsBySeller = new TreeMap<>();
        for (CartItem cartItem : cartItems) {
            itemsBySeller.computeIfAbsent(cartItem.getProduct().getSeller().getId(), ignored -> new ArrayList<>())
                    .add(cartItem);
        }

        for (List<CartItem> sellerItems : itemsBySeller.values()) {
            Seller seller = sellerItems.get(0).getProduct().getSeller();
            BigDecimal sellerTotal = sellerItems.stream()
                    .map(item -> lineTotal(item.getProduct(), item.getQuantity()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            Order sellerOrder = createOrder(
                    customer, OrderType.SELLER_SUBORDER, seller, checkout, sellerTotal, currency);
            sellerOrder = orderRepository.save(sellerOrder);

            List<OrderItem> orderItems = new ArrayList<>();
            for (CartItem cartItem : sellerItems) {
                Product product = cartItem.getProduct();
                OrderItem orderItem = new OrderItem();
                orderItem.setOrder(sellerOrder);
                orderItem.setSeller(seller);
                orderItem.setProduct(product);
                orderItem.setProductName(product.getName());
                orderItem.setProductSku(product.getSku());
                orderItem.setUnitPrice(product.getPrice());
                orderItem.setQuantity(cartItem.getQuantity());
                orderItem.setLineTotal(lineTotal(product, cartItem.getQuantity()));
                orderItems.add(orderItem);
            }
            orderItemRepository.saveAll(orderItems);
        }

        cartService.clearCartItems(cartItems);
        return toResponse(checkout, true);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getCustomerOrders(String customerEmail, Pageable pageable) {
        Page<OrderResponse> page = orderRepository
                .findAllByCustomer_EmailAndTypeOrderByCreatedAtDesc(
                        customerEmail, OrderType.CHECKOUT, pageable)
                .map(order -> toResponse(order, true));
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public OrderResponse getCustomerOrder(String customerEmail, Long orderId) {
        Order order = orderRepository.findByIdAndCustomer_EmailAndType(
                        orderId, customerEmail, OrderType.CHECKOUT)
                .orElseThrow(() -> ApiException.notFound("Order"));
        return toResponse(order, true);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponse cancelCustomerOrder(String customerEmail, Long orderId) {
        Order checkout = orderRepository.findCustomerOrderForUpdate(
                        orderId, customerEmail, OrderType.CHECKOUT)
                .orElseThrow(() -> ApiException.notFound("Order"));
        ensureNotPaid(checkout);
        if (checkout.getStatus() == OrderStatus.CANCELLED) {
            throw ApiException.conflict("Order has already been cancelled");
        }
        List<Order> sellerOrders = orderRepository.findAllByParentOrder_IdOrderByIdAsc(checkout.getId());
        if (sellerOrders.isEmpty() || sellerOrders.stream().anyMatch(order ->
                order.getStatus() != OrderStatus.PLACED
                        && order.getStatus() != OrderStatus.CONFIRMED
                        && order.getStatus() != OrderStatus.CANCELLED)) {
            throw ApiException.conflict("Order can no longer be cancelled because processing has started");
        }

        for (Order sellerOrder : sellerOrders) {
            if (sellerOrder.getStatus() != OrderStatus.CANCELLED) {
                restoreAndCancel(sellerOrder);
            }
        }
        checkout.setPaymentStatus(PaymentStatus.CANCELLED);
        checkout.setStatus(OrderStatus.CANCELLED);
        return toResponse(checkout, true);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getSellerOrders(String sellerEmail, Pageable pageable) {
        requireApprovedSeller(sellerEmail);
        Page<OrderResponse> page = orderRepository
                .findAllBySeller_User_EmailAndTypeOrderByCreatedAtDesc(
                        sellerEmail, OrderType.SELLER_SUBORDER, pageable)
                .map(order -> toResponse(order, false));
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public OrderResponse getSellerOrder(String sellerEmail, Long orderId) {
        requireApprovedSeller(sellerEmail);
        Order order = orderRepository.findByIdAndSeller_User_EmailAndType(
                        orderId, sellerEmail, OrderType.SELLER_SUBORDER)
                .orElseThrow(() -> ApiException.notFound("Order"));
        return toResponse(order, false);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponse updateSellerOrderStatus(String sellerEmail, Long orderId, OrderStatus nextStatus) {
        requireApprovedSeller(sellerEmail);
        Order visibleOrder = orderRepository.findByIdAndSeller_User_EmailAndType(
                        orderId, sellerEmail, OrderType.SELLER_SUBORDER)
                .orElseThrow(() -> ApiException.notFound("Order"));
        Long parentId = visibleOrder.getParentOrder().getId();
        Order checkout = orderRepository.findOrderForUpdate(parentId, OrderType.CHECKOUT)
                .orElseThrow(() -> ApiException.notFound("Order"));
        Order sellerOrder = orderRepository.findSellerOrderForUpdate(
                        orderId, sellerEmail, OrderType.SELLER_SUBORDER)
                .orElseThrow(() -> ApiException.notFound("Order"));

        // Refresh under the write lock so we validate the latest committed status, not Hibernate's L1 cache.
        entityManager.refresh(sellerOrder, LockModeType.PESSIMISTIC_WRITE);
        OrderStatus expectedNextStatus = switch (sellerOrder.getStatus()) {
            case PLACED -> OrderStatus.CONFIRMED;
            case CONFIRMED -> OrderStatus.PROCESSING;
            case PROCESSING -> OrderStatus.SHIPPED;
            case SHIPPED -> OrderStatus.DELIVERED;
            default -> null;
        };
        if (expectedNextStatus == null || nextStatus != expectedNextStatus) {
            throw ApiException.conflict("Order status can only advance to the next valid fulfillment stage");
        }

        sellerOrder.setStatus(nextStatus);
        if (nextStatus == OrderStatus.DELIVERED) {
            sellerOrder.setPaymentStatus(PaymentStatus.PAID);
            commissionService.recordDelivery(sellerOrder, orderItemRepository.findAllByOrder_IdOrderByIdAsc(orderId));
        }
        updateParentStatus(checkout);
        return toResponse(sellerOrder, false);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponse cancelSellerOrder(String sellerEmail, Long orderId) {
        requireApprovedSeller(sellerEmail);
        Order visibleOrder = orderRepository.findByIdAndSeller_User_EmailAndType(
                        orderId, sellerEmail, OrderType.SELLER_SUBORDER)
                .orElseThrow(() -> ApiException.notFound("Order"));
        Order checkout = orderRepository.findOrderForUpdate(
                        visibleOrder.getParentOrder().getId(), OrderType.CHECKOUT)
                .orElseThrow(() -> ApiException.notFound("Order"));
        ensureNotPaid(checkout);
        Order sellerOrder = orderRepository.findSellerOrderForUpdate(
                        orderId, sellerEmail, OrderType.SELLER_SUBORDER)
                .orElseThrow(() -> ApiException.notFound("Order"));
        entityManager.refresh(sellerOrder, LockModeType.PESSIMISTIC_WRITE);
        if (sellerOrder.getStatus() != OrderStatus.PLACED
                && sellerOrder.getStatus() != OrderStatus.CONFIRMED) {
            throw ApiException.conflict("Seller order can only be cancelled before processing starts");
        }

        restoreAndCancel(sellerOrder);
        recalculateCheckoutTotal(checkout);
        updateParentStatus(checkout);
        return toResponse(sellerOrder, false);
    }

    private String validateCheckoutItems(List<CartItem> cartItems) {
        String currency = cartItems.get(0).getProduct().getCurrency();
        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();
            productService.ensurePurchasable(product);
            if (!currency.equals(product.getCurrency())) {
                throw ApiException.conflict(
                        "A single checkout must use one currency; remove products in other currencies first");
            }
            if (cartItem.getQuantity() <= 0 || product.getPrice() == null) {
                throw ApiException.conflict("Cart contains an invalid product quantity or price");
            }
        }
        return currency;
    }

    private BigDecimal lineTotal(Product product, int quantity) {
        return product.getPrice().multiply(BigDecimal.valueOf(quantity));
    }

    private Order createOrder(
            AppUser customer,
            OrderType type,
            Seller seller,
            Order parentOrder,
            BigDecimal total,
            String currency) {
        Order order = new Order();
        order.setType(type);
        order.setCustomer(customer);
        order.setSeller(seller);
        order.setParentOrder(parentOrder);
        order.setShippingRecipient(customer.getRecipientName());
        order.setShippingPhone(customer.getPhone());
        order.setShippingAddressLine1(customer.getAddressLine1());
        order.setShippingAddressLine2(customer.getAddressLine2());
        order.setShippingCity(customer.getCity());
        order.setShippingRegion(customer.getRegion());
        order.setShippingPostalCode(customer.getPostalCode());
        order.setShippingCountry(customer.getCountry());
        order.setStatus(OrderStatus.PLACED);
        order.setTotalAmount(total);
        order.setCurrency(currency);
        return order;
    }

    private void restoreAndCancel(Order sellerOrder) {
        for (OrderItem item : orderItemRepository.findAllByOrder_IdOrderByIdAsc(sellerOrder.getId())) {
            productService.lockAndRestoreStock(item.getProduct(), item.getQuantity());
        }
        sellerOrder.setPaymentStatus(PaymentStatus.CANCELLED);
        sellerOrder.setStatus(OrderStatus.CANCELLED);
    }

    private void updateParentStatus(Order checkout) {
        List<Order> sellerOrders = orderRepository.findAllByParentOrder_IdOrderByIdAsc(checkout.getId());
        if (sellerOrders.stream().noneMatch(order -> order.getPaymentStatus() == PaymentStatus.PENDING)) {
            checkout.setPaymentStatus(checkout.getTotalAmount().signum() == 0 ? PaymentStatus.CANCELLED : PaymentStatus.PAID);
        }
        // Check CANCELLED before DELIVERED so a mix of cancelled and delivered suborders stays PARTIALLY_CANCELLED.
        if (sellerOrders.stream().allMatch(order -> order.getStatus() == OrderStatus.CANCELLED)) {
            checkout.setPaymentStatus(PaymentStatus.CANCELLED);
            checkout.setStatus(OrderStatus.CANCELLED);
        } else if (sellerOrders.stream().anyMatch(order -> order.getStatus() == OrderStatus.CANCELLED)) {
            checkout.setStatus(OrderStatus.PARTIALLY_CANCELLED);
        } else if (sellerOrders.stream().allMatch(order -> order.getStatus() == OrderStatus.DELIVERED)) {
            checkout.setStatus(OrderStatus.DELIVERED);
        } else if (sellerOrders.stream().anyMatch(order -> order.getStatus() == OrderStatus.SHIPPED)) {
            checkout.setStatus(OrderStatus.SHIPPED);
        } else if (sellerOrders.stream().anyMatch(order -> order.getStatus() == OrderStatus.PROCESSING)) {
            checkout.setStatus(OrderStatus.PROCESSING);
        } else if (sellerOrders.stream().anyMatch(order -> order.getStatus() == OrderStatus.CONFIRMED)) {
            checkout.setStatus(OrderStatus.CONFIRMED);
        } else {
            checkout.setStatus(OrderStatus.PLACED);
        }
    }

    private void recalculateCheckoutTotal(Order checkout) {
        BigDecimal remainingTotal = orderRepository.findAllByParentOrder_IdOrderByIdAsc(checkout.getId())
                .stream()
                .filter(order -> order.getStatus() != OrderStatus.CANCELLED)
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        checkout.setTotalAmount(remainingTotal);
    }

    private void ensureNotPaid(Order checkout) {
        if (checkout.getPaymentStatus() == PaymentStatus.PAID) {
            throw ApiException.conflict("Paid orders cannot be cancelled");
        }
    }

    @Transactional(readOnly = true)
    public long countCheckoutOrders() {
        return orderRepository.countByType(OrderType.CHECKOUT);
    }

    @Transactional(readOnly = true)
    public List<OrderStatusStatisticResponse> getCheckoutOrderStatusStatistics() {
        Map<OrderStatus, Long> countsByStatus = new EnumMap<>(OrderStatus.class);
        for (OrderStatusCountProjection projection :
                orderRepository.countByStatusAndType(OrderType.CHECKOUT)) {
            countsByStatus.put(projection.getStatus(), projection.getOrderCount());
        }
        return Arrays.stream(OrderStatus.values())
                .map(status -> new OrderStatusStatisticResponse(
                        status, countsByStatus.getOrDefault(status, 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public long countSellerOrders(String sellerEmail) {
        return orderRepository.countBySeller_User_EmailAndType(sellerEmail, OrderType.SELLER_SUBORDER);
    }

    @Transactional(readOnly = true)
    public long countSellerPendingOrders(String sellerEmail, List<OrderStatus> pendingStatuses) {
        return orderRepository.countBySeller_User_EmailAndTypeAndStatusIn(
                sellerEmail, OrderType.SELLER_SUBORDER, pendingStatuses);
    }

    @Transactional(readOnly = true)
    public long countCustomerOrders(String customerEmail) {
        return orderRepository.countByCustomer_EmailAndType(customerEmail, OrderType.CHECKOUT);
    }

    @Transactional(readOnly = true)
    public List<CustomerRecentOrderResponse> getRecentCustomerOrders(String customerEmail, int limit) {
        return orderRepository
                .findAllByCustomer_EmailAndTypeOrderByCreatedAtDesc(
                        customerEmail, OrderType.CHECKOUT, PageRequest.of(0, limit))
                .map(order -> new CustomerRecentOrderResponse(
                        order.getId(),
                        order.getStatus(),
                        order.getTotalAmount(),
                        order.getCurrency(),
                        order.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CustomerRecentPurchaseResponse> getRecentCustomerPurchases(
            String customerEmail, List<OrderStatus> excludedStatuses, int limit) {
        return orderItemRepository
                .findRecentPurchases(
                        customerEmail,
                        OrderType.SELLER_SUBORDER,
                        excludedStatuses,
                        PageRequest.of(0, limit))
                .map(item -> new CustomerRecentPurchaseResponse(
                        item.getId(),
                        item.getOrder().getId(),
                        item.getProduct().getId(),
                        item.getProductName(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getOrder().getCurrency(),
                        item.getOrder().getStatus(),
                        item.getOrder().getCreatedAt()))
                .toList();
    }

    private Seller requireApprovedSeller(String sellerEmail) {
        return sellerManagementService.requireApprovedActiveSeller(sellerEmail);
    }

    private OrderResponse toResponse(Order order, boolean includeSellerOrders) {
        List<OrderItemResponse> items = orderItemRepository
                .findAllByOrder_IdOrderByIdAsc(order.getId())
                .stream()
                .map(item -> new OrderItemResponse(
                        item.getId(),
                        item.getProduct().getId(),
                        item.getProductName(),
                        item.getProductSku(),
                        item.getUnitPrice(),
                        item.getQuantity(),
                        item.getLineTotal()))
                .toList();
        List<OrderResponse> sellerOrders = includeSellerOrders
                ? orderRepository.findAllByParentOrder_IdOrderByIdAsc(order.getId()).stream()
                        .map(child -> toResponse(child, false))
                        .toList()
                : List.of();
        return new OrderResponse(
                order.getId(),
                order.getType(),
                order.getParentOrder() == null ? null : order.getParentOrder().getId(),
                order.getSeller() == null ? null : order.getSeller().getId(),
                order.getSeller() == null ? null : order.getSeller().getBusinessName(),
                order.getStatus(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getTotalAmount(),
                order.getCurrency(),
                items,
                sellerOrders,
                new ShippingAddressResponse(
                        order.getShippingRecipient(),
                        order.getShippingPhone(),
                        order.getShippingAddressLine1(),
                        order.getShippingAddressLine2(),
                        order.getShippingCity(),
                        order.getShippingRegion(),
                        order.getShippingPostalCode(),
                        order.getShippingCountry()),
                order.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getAllOrders(Pageable pageable) {
        return PageResponse.from(orderRepository.findAllByTypeOrderByCreatedAtDesc(OrderType.CHECKOUT, pageable)
                .map(order -> toResponse(order, true)));
    }
}
