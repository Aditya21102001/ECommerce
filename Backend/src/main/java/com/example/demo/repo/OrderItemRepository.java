package com.example.demo.repo;

import com.example.demo.entity.OrderItem;
import com.example.demo.entity.Enums.OrderStatus;
import com.example.demo.entity.Enums.OrderType;
import java.util.List;
import java.util.Collection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    List<OrderItem> findAllByOrder_IdOrderByIdAsc(Long orderId);

    @Query("""
            select item from OrderItem item
            where item.order.customer.email = :customerEmail
              and item.order.type = :type
              and item.order.status not in :excludedStatuses
            order by item.order.createdAt desc, item.id desc
            """)
    Page<OrderItem> findRecentPurchases(
            @Param("customerEmail") String customerEmail,
            @Param("type") OrderType type,
            @Param("excludedStatuses") Collection<OrderStatus> excludedStatuses,
            Pageable pageable);
}
