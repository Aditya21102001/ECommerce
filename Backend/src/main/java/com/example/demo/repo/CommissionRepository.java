package com.example.demo.repo;

import com.example.demo.repo.SellerEarningRepository.CurrencyAmountProjection;
import com.example.demo.entity.Commission;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CommissionRepository extends JpaRepository<Commission, Long> {

    Optional<Commission> findByOrderItem_Id(Long orderItemId);

    Page<Commission> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("""
            select commission.currency as currency, coalesce(sum(commission.amount), 0) as amount
            from Commission commission
            group by commission.currency
            """)
    List<CurrencyAmountProjection> sumAmountsGroupedByCurrency();

}
