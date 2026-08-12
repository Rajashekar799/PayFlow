package com.payflow.service;

import com.payflow.dto.DashboardStatsResponse;
import com.payflow.dto.PaymentResponse;
import com.payflow.entity.PaymentStatus;
import com.payflow.mapper.PaymentMapper;
import com.payflow.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class DashboardService {

    private static final Logger log = LoggerFactory.getLogger(DashboardService.class);

    private final PaymentRepository paymentRepository;
    private final PaymentMapper paymentMapper;

    public DashboardService(PaymentRepository paymentRepository, PaymentMapper paymentMapper) {
        this.paymentRepository = paymentRepository;
        this.paymentMapper = paymentMapper;
    }

    /**
     * Cached in Redis for 5 minutes. Evicted whenever a webhook changes a
     * payment status so the dashboard stays fresh.
     */
    @Cacheable(cacheNames = "dashboard", key = "'merchant-' + #merchantId")
    @Transactional(readOnly = true)
    public DashboardStatsResponse merchantStats(Long merchantId) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        Instant startOfDay = today.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant endOfDay = today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        long total = paymentRepository.countByMerchantId(merchantId);
        long successful = paymentRepository.countByMerchantIdAndStatus(merchantId, PaymentStatus.SUCCESS);
        long pending = paymentRepository.countByMerchantIdAndStatus(merchantId, PaymentStatus.PENDING)
                + paymentRepository.countByMerchantIdAndStatus(merchantId, PaymentStatus.INITIATED)
                + paymentRepository.countByMerchantIdAndStatus(merchantId, PaymentStatus.CREATED);
        long failed = paymentRepository.countByMerchantIdAndStatus(merchantId, PaymentStatus.FAILED);
        BigDecimal totalSuccessfulAmount = paymentRepository.sumSuccessfulAmountByMerchantId(merchantId);
        BigDecimal todayCollections = paymentRepository.sumSuccessfulAmountBetween(merchantId, startOfDay, endOfDay);
        long todaySuccessCount = paymentRepository.countByMerchantIdAndStatusAndCreatedAtBetween(
                merchantId, PaymentStatus.SUCCESS, startOfDay, endOfDay);

        List<PaymentResponse> recent = paymentRepository
                .findTop10ByMerchantIdOrderByCreatedAtDesc(merchantId)
                .stream()
                .map(paymentMapper::toResponse)
                .toList();

        return new DashboardStatsResponse(
                total, successful, pending, failed, totalSuccessfulAmount,
                todayCollections, todaySuccessCount, recent
        );
    }

    @CacheEvict(cacheNames = "dashboard", allEntries = true)
    public void evictAll() {
        log.debug("Dashboard cache evicted");
    }
}
