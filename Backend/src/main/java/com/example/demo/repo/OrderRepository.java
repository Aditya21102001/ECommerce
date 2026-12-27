package com.example.demo.repo;

import com.example.demo.entity.Enums.OrderStatus;
import com.example.demo.entity.Enums.OrderType;
import com.example.demo.entity.Order;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Page<Order> findAllByCustomer_EmailAndTypeOrderByCreatedAtDesc(
            String customerEmail, OrderType type, Pageable pageable);

    Page<Order> findAllBySeller_User_EmailAndTypeOrderByCreatedAtDesc(
            String sellerEmail, OrderType type, Pageable pageable);

    long countByCustomer_EmailAndType(String customerEmail, OrderType type);

    long countByType(OrderType type);

    long countBySeller_User_EmailAndType(String sellerEmail, OrderType type);

    long countBySeller_User_EmailAndTypeAndStatusIn(
            String sellerEmail, OrderType type, Collection<OrderStatus> statuses);

    @Query("""
            select purchaseOrder.status as status, count(purchaseOrder) as orderCount
            from Order purchaseOrder
            where purchaseOrder.type = :type
            group by purchaseOrder.status
            """)
    List<OrderStatusCountProjection> countByStatusAndType(@Param("type") OrderType type);

    Optional<Order> findByIdAndCustomer_EmailAndType(Long id, String customerEmail, OrderType type);

    Optional<Order> findByIdAndSeller_User_EmailAndType(Long id, String sellerEmail, OrderType type);

    List<Order> findAllByParentOrder_IdOrderByIdAsc(Long parentOrderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select purchaseOrder from Order purchaseOrder
            where purchaseOrder.id = :orderId
              and purchaseOrder.customer.email = :customerEmail
              and purchaseOrder.type = :type
            """)
    Optional<Order> findCustomerOrderForUpdate(
            @Param("orderId") Long orderId,
            @Param("customerEmail") String customerEmail,
            @Param("type") OrderType type);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select purchaseOrder from Order purchaseOrder
            where purchaseOrder.id = :orderId
              and purchaseOrder.seller.user.email = :sellerEmail
              and purchaseOrder.type = :type
            """)
    Optional<Order> findSellerOrderForUpdate(
            @Param("orderId") Long orderId,
            @Param("sellerEmail") String sellerEmail,
            @Param("type") OrderType type);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select purchaseOrder from Order purchaseOrder
            where purchaseOrder.id = :orderId
              and purchaseOrder.type = :type
            """)
    Optional<Order> findOrderForUpdate(@Param("orderId") Long orderId, @Param("type") OrderType type);

    Page<Order> findAllByTypeOrderByCreatedAtDesc(OrderType type, Pageable pageable);

    interface OrderStatusCountProjection {
        OrderStatus getStatus();
        Long getOrderCount();
    }
}
