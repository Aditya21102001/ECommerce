package com.example.demo.repo;

import com.example.demo.entity.Seller;
import com.example.demo.entity.Enums.SellerStatus;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SellerRepository extends JpaRepository<Seller, Long> {

    Optional<Seller> findByUser_Email(String email);

    long countByStatus(SellerStatus status);
}
