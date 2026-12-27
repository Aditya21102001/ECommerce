package com.example.demo.service;

import com.example.demo.exception.ApiException;
import com.example.demo.dto.CommonDtos.CurrencyAmountResponse;
import com.example.demo.dto.DashboardDtos.MonthlySalesStatisticResponse;
import com.example.demo.dto.CommonDtos.PageResponse;
import com.example.demo.entity.Order;
import com.example.demo.entity.OrderItem;
import com.example.demo.entity.Enums.OrderStatus;
import com.example.demo.entity.Enums.OrderType;
import com.example.demo.dto.OrderDtos.CommissionResponse;
import com.example.demo.dto.OrderDtos.SellerEarningResponse;
import com.example.demo.entity.Commission;
import com.example.demo.entity.Enums.CommissionStatus;
import com.example.demo.entity.SellerEarning;
import com.example.demo.entity.Enums.SellerEarningStatus;
import com.example.demo.repo.CommissionRepository;
import com.example.demo.repo.SellerEarningRepository.CurrencyAmountProjection;
import com.example.demo.repo.SellerEarningRepository;
import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommissionService {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private final CommissionRepository commissionRepository;
    private final SellerEarningRepository sellerEarningRepository;
    private final SellerManagementService sellerManagementService;
    private final BigDecimal commissionRate;

    public CommissionService(
            CommissionRepository commissionRepository,
            SellerEarningRepository sellerEarningRepository,
            SellerManagementService sellerManagementService,
            @Value("${shopsphere.commission.rate-percentage:13.00}") BigDecimal commissionRate) {
        this.commissionRepository = commissionRepository;
        this.sellerEarningRepository = sellerEarningRepository;
        this.sellerManagementService = sellerManagementService;
        this.commissionRate = commissionRate;
    }

    @PostConstruct
    void validateCommissionRate() {
        if (commissionRate.compareTo(BigDecimal.ZERO) < 0
                || commissionRate.compareTo(ONE_HUNDRED) > 0
                || commissionRate.stripTrailingZeros().scale() > 2) {
            throw new IllegalStateException("ShopSphere commission rate must be between 0 and 100 with at most 2 decimals");
        }
    }

    @Transactional
    public void recordDelivery(Order sellerOrder, List<OrderItem> items) {
        if (sellerOrder.getStatus() != OrderStatus.DELIVERED) {
            throw ApiException.conflict("Delivery required before recording earnings");
        }
        for (OrderItem item : items) {
            if (sellerOrder.getSeller() == null
                    || sellerOrder.getType() != OrderType.SELLER_SUBORDER
                    || commissionRepository.findByOrderItem_Id(item.getId()).isPresent()
                    || sellerEarningRepository.findByOrderItem_Id(item.getId()).isPresent()) {
                throw ApiException.conflict("Commission or seller earning already exists for this order");
            }

            BigDecimal commissionAmount = calculateCommission(item.getLineTotal());
            Commission commission = new Commission();
            commission.setOrderItem(item);
            commission.setSeller(item.getSeller());
            commission.setRatePercentage(commissionRate.setScale(2, RoundingMode.HALF_UP));
            commission.setAmount(commissionAmount);
            commission.setCurrency(sellerOrder.getCurrency());
            commission.setStatus(CommissionStatus.EARNED);
            commissionRepository.save(commission);

            SellerEarning earning = new SellerEarning();
            earning.setOrderItem(item);
            earning.setSeller(item.getSeller());
            earning.setGrossAmount(item.getLineTotal());
            earning.setCommissionAmount(commissionAmount);
            // Derive net from gross - commission so the two always sum back to gross with no rounding drift.
            earning.setNetAmount(item.getLineTotal().subtract(commissionAmount));
            earning.setCurrency(sellerOrder.getCurrency());
            earning.setStatus(SellerEarningStatus.AVAILABLE);
            sellerEarningRepository.save(earning);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<SellerEarningResponse> getAllEarnings(Pageable pageable) {
        return PageResponse.from(sellerEarningRepository.findAll(pageable).map(this::toEarningResponse));
    }

    @Transactional(readOnly = true)
    public PageResponse<SellerEarningResponse> getSellerEarnings(String sellerEmail, Pageable pageable) {
        requireApprovedSeller(sellerEmail);
        Page<SellerEarningResponse> page = sellerEarningRepository
                .findAllBySeller_User_EmailOrderByCreatedAtDescIdDesc(sellerEmail, pageable)
                .map(this::toEarningResponse);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public PageResponse<CommissionResponse> getCommissions(Pageable pageable) {
        Page<CommissionResponse> page = commissionRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(this::toCommissionResponse);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public List<CurrencyAmountResponse> getTotalSales() {
        return toCurrencyAmounts(sellerEarningRepository.totalSales());
    }

    @Transactional(readOnly = true)
    public List<CurrencyAmountResponse> getTotalCommissions() {
        return toCurrencyAmounts(commissionRepository.sumAmountsGroupedByCurrency());
    }

    @Transactional(readOnly = true)
    public List<CurrencyAmountResponse> getSellerGrossSales(String sellerEmail) {
        return toCurrencyAmounts(
                sellerEarningRepository.sumGrossAmountsBySellerEmailGroupedByCurrency(sellerEmail));
    }

    @Transactional(readOnly = true)
    public List<CurrencyAmountResponse> getSellerNetSales(String sellerEmail) {
        return toCurrencyAmounts(
                sellerEarningRepository.sumNetAmountsBySellerEmailGroupedByCurrency(sellerEmail));
    }

    @Transactional(readOnly = true)
    public List<CurrencyAmountResponse> getSellerAvailableNetSales(String sellerEmail) {
        return toCurrencyAmounts(
                sellerEarningRepository.sumAvailableNetAmountsBySellerEmailGroupedByCurrency(
                        sellerEmail, SellerEarningStatus.AVAILABLE));
    }

    @Transactional(readOnly = true)
    public List<MonthlySalesStatisticResponse> getSellerMonthlySales(
            String sellerEmail, List<CurrencyAmountResponse> sellerCurrencies, int monthsToReport) {
        YearMonth currentMonth = YearMonth.now();
        YearMonth firstMonth = currentMonth.minusMonths(monthsToReport - 1L);
        Map<MonthCurrency, SellerEarningRepository.MonthlySalesProjection> monthlyTotals = new HashMap<>();
        for (SellerEarningRepository.MonthlySalesProjection projection :
                sellerEarningRepository.findMonthlySalesBySellerEmail(
                        sellerEmail, firstMonth.atDay(1).atStartOfDay())) {
            YearMonth month = YearMonth.of(projection.getYearValue(), projection.getMonthValue());
            monthlyTotals.put(new MonthCurrency(month, projection.getCurrency()), projection);
        }

        TreeSet<String> currencies = new TreeSet<>();
        sellerCurrencies.forEach(total -> currencies.add(total.currency()));
        List<MonthlySalesStatisticResponse> result = new ArrayList<>();
        for (YearMonth month = firstMonth; !month.isAfter(currentMonth); month = month.plusMonths(1)) {
            for (String currency : currencies) {
                SellerEarningRepository.MonthlySalesProjection projection =
                        monthlyTotals.get(new MonthCurrency(month, currency));
                result.add(new MonthlySalesStatisticResponse(
                        month.toString(),
                        currency,
                        projection == null ? BigDecimal.ZERO : projection.getTotalSales(),
                        projection == null ? 0L : projection.getOrderCount()));
            }
        }
        return result;
    }

    private BigDecimal calculateCommission(BigDecimal grossAmount) {
        return grossAmount.multiply(commissionRate)
                .divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);
    }

    private List<CurrencyAmountResponse> toCurrencyAmounts(
            Collection<CurrencyAmountProjection> projections) {
        return projections.stream()
                .map(projection -> new CurrencyAmountResponse(projection.getCurrency(), projection.getAmount()))
                .toList();
    }

    private void requireApprovedSeller(String sellerEmail) {
        sellerManagementService.requireApprovedActiveSeller(sellerEmail);
    }

    private record MonthCurrency(YearMonth month, String currency) {
    }

    private SellerEarningResponse toEarningResponse(SellerEarning earning) {
        return new SellerEarningResponse(
                earning.getId(),
                earning.getOrderItem().getOrder().getId(),
                earning.getOrderItem().getId(),
                earning.getSeller().getId(),
                earning.getGrossAmount(),
                earning.getCommissionAmount(),
                earning.getNetAmount(),
                earning.getCurrency(),
                earning.getStatus(),
                earning.getCreatedAt());
    }

    private CommissionResponse toCommissionResponse(Commission commission) {
        Order order = commission.getOrderItem().getOrder();
        return new CommissionResponse(
                commission.getId(),
                order.getId(),
                commission.getOrderItem().getId(),
                order.getSeller().getId(),
                order.getSeller().getBusinessName(),
                commission.getRatePercentage(),
                commission.getAmount(),
                commission.getCurrency(),
                commission.getStatus(),
                commission.getCreatedAt());
    }
}
