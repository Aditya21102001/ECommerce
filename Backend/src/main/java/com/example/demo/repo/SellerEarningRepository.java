package com.example.demo.repo;

import com.example.demo.entity.Enums.SellerEarningStatus;
import com.example.demo.entity.SellerEarning;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SellerEarningRepository extends JpaRepository<SellerEarning, Long> {

    Page<SellerEarning> findAllBySeller_User_EmailOrderByCreatedAtDescIdDesc(
            String sellerEmail, Pageable pageable);

    Optional<SellerEarning> findByOrderItem_Id(Long orderItemId);

    @Query("""
            select earning.currency as currency, coalesce(sum(earning.grossAmount), 0) as amount
            from SellerEarning earning
            where earning.seller.user.email = :sellerEmail
            group by earning.currency
            """)
    List<CurrencyAmountProjection> sumGrossAmountsBySellerEmailGroupedByCurrency(
            @Param("sellerEmail") String sellerEmail);

    @Query("""
            select earning.currency as currency, coalesce(sum(earning.netAmount), 0) as amount
            from SellerEarning earning
            where earning.seller.user.email = :sellerEmail
            group by earning.currency
            """)
    List<CurrencyAmountProjection> sumNetAmountsBySellerEmailGroupedByCurrency(
            @Param("sellerEmail") String sellerEmail);

    @Query("""
            select earning.currency as currency, coalesce(sum(earning.netAmount), 0) as amount
            from SellerEarning earning
            where earning.seller.user.email = :sellerEmail
              and earning.status = :status
            group by earning.currency
            """)
    List<CurrencyAmountProjection> sumAvailableNetAmountsBySellerEmailGroupedByCurrency(
            @Param("sellerEmail") String sellerEmail, @Param("status") SellerEarningStatus status);

    @Query("""
            select function('year', earning.createdAt) as yearValue,
                   function('month', earning.createdAt) as monthValue,
                   earning.currency as currency,
                   coalesce(sum(earning.grossAmount), 0) as totalSales,
                   count(distinct earning.orderItem.order.id) as orderCount
            from SellerEarning earning
            where earning.seller.user.email = :sellerEmail
              and earning.createdAt >= :since
            group by function('year', earning.createdAt),
                     function('month', earning.createdAt),
                     earning.currency
            order by function('year', earning.createdAt),
                     function('month', earning.createdAt)
            """)
    List<MonthlySalesProjection> findMonthlySalesBySellerEmail(
            @Param("sellerEmail") String sellerEmail, @Param("since") LocalDateTime since);

    @Query("select e.currency as currency, sum(e.grossAmount) as amount from SellerEarning e group by e.currency")
    List<CurrencyAmountProjection> totalSales();

    interface CurrencyAmountProjection {
        String getCurrency();
        BigDecimal getAmount();
    }

    interface MonthlySalesProjection {
        Integer getYearValue();
        Integer getMonthValue();
        String getCurrency();
        BigDecimal getTotalSales();
        Long getOrderCount();
    }
}
