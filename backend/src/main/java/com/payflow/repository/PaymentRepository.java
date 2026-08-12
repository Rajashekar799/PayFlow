package com.payflow.repository;

import com.payflow.entity.Payment;
import com.payflow.entity.PaymentStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long>, JpaSpecificationExecutor<Payment> {

    Optional<Payment> findByPaymentReference(String paymentReference);

    Optional<Payment> findByGatewayTransactionId(String gatewayTransactionId);

    boolean existsByPaymentReference(String paymentReference);

    List<Payment> findTop10ByMerchantIdOrderByCreatedAtDesc(Long merchantId);

    long countByMerchantId(Long merchantId);

    long countByMerchantIdAndStatus(Long merchantId, PaymentStatus status);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.merchantId = :merchantId AND p.status = 'SUCCESS'")
    BigDecimal sumSuccessfulAmountByMerchantId(@Param("merchantId") Long merchantId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.merchantId = :merchantId AND p.status = 'SUCCESS' AND p.createdAt >= :from AND p.createdAt <= :to")
    BigDecimal sumSuccessfulAmountBetween(@Param("merchantId") Long merchantId, @Param("from") Instant from, @Param("to") Instant to);

    long countByMerchantIdAndStatusAndCreatedAtBetween(Long merchantId, PaymentStatus status, Instant from, Instant to);

    long countByStatus(PaymentStatus status);

    long count();

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.status = 'SUCCESS'")
    BigDecimal sumAllSuccessfulAmount();
}
