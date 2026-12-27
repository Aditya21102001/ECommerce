package com.example.demo.repo;

import com.example.demo.entity.Store;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoreRepository extends JpaRepository<Store, Long> {

    boolean existsBySlug(String slug);

    boolean existsBySlugAndSeller_IdNot(String slug, Long sellerId);

    boolean existsBySeller_Id(Long sellerId);

    Optional<Store> findBySeller_User_Email(String email);
}
