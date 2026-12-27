package com.example.demo.repo;

import com.example.demo.entity.CartItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    Optional<CartItem> findByCart_IdAndProduct_Id(Long cartId, Long productId);

    List<CartItem> findAllByCart_IdOrderByCreatedAtAscIdAsc(Long cartId);

    Optional<CartItem> findByIdAndCart_Customer_Email(Long itemId, String email);
}
