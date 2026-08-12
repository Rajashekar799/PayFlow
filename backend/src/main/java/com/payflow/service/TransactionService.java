package com.payflow.service;

import com.payflow.dto.PageResponse;
import com.payflow.dto.PaymentResponse;
import com.payflow.entity.PaymentStatus;
import com.payflow.exception.ResourceNotFoundException;
import com.payflow.mapper.PaymentMapper;
import com.payflow.repository.PaymentRepository;
import com.payflow.repository.PaymentSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class TransactionService {

    private final PaymentRepository paymentRepository;
    private final PaymentMapper paymentMapper;

    public TransactionService(PaymentRepository paymentRepository, PaymentMapper paymentMapper) {
        this.paymentRepository = paymentRepository;
        this.paymentMapper = paymentMapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> listForMerchant(Long merchantId,
                                                         PaymentStatus status,
                                                         Instant from,
                                                         Instant to,
                                                         Pageable pageable) {
        Page<PaymentResponse> page = paymentRepository
                .findAll(PaymentSpecifications.forMerchant(merchantId, status, from, to), pageable)
                .map(paymentMapper::toResponse);
        return PageResponse.of(page);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getForMerchant(Long merchantId, Long transactionId) {
        return paymentRepository.findById(transactionId)
                .filter(p -> p.getMerchantId().equals(merchantId))
                .map(paymentMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found."));
    }
}
