package com.payflow.service;

import com.payflow.dto.AdminStatsResponse;
import com.payflow.dto.MerchantDto;
import com.payflow.dto.PageResponse;
import com.payflow.dto.PaymentResponse;
import com.payflow.entity.PaymentStatus;
import com.payflow.entity.Role;
import com.payflow.entity.User;
import com.payflow.mapper.PaymentMapper;
import com.payflow.mapper.UserMapper;
import com.payflow.repository.PaymentRepository;
import com.payflow.repository.PaymentSpecifications;
import com.payflow.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final UserMapper userMapper;
    private final PaymentMapper paymentMapper;

    public AdminService(UserRepository userRepository,
                        PaymentRepository paymentRepository,
                        UserMapper userMapper,
                        PaymentMapper paymentMapper) {
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
        this.userMapper = userMapper;
        this.paymentMapper = paymentMapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<MerchantDto> listMerchants(Pageable pageable) {
        Page<MerchantDto> page = userRepository.findByRole(Role.MERCHANT, pageable)
                .map(userMapper::toMerchantDto);
        return PageResponse.of(page);
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> listTransactions(PaymentStatus status,
                                                          Instant from,
                                                          Instant to,
                                                          Pageable pageable) {
        Page<PaymentResponse> page = paymentRepository
                .findAll(PaymentSpecifications.forAdmin(status, from, to), pageable)
                .map(paymentMapper::toResponse);
        return PageResponse.of(page);
    }

    @Transactional(readOnly = true)
    public AdminStatsResponse stats() {
        long totalMerchants = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.MERCHANT)
                .count();
        long total = paymentRepository.count();
        long successful = paymentRepository.countByStatus(PaymentStatus.SUCCESS);
        long pending = paymentRepository.countByStatus(PaymentStatus.PENDING)
                + paymentRepository.countByStatus(PaymentStatus.INITIATED)
                + paymentRepository.countByStatus(PaymentStatus.CREATED);
        long failed = paymentRepository.countByStatus(PaymentStatus.FAILED);
        BigDecimal totalSuccessfulAmount = paymentRepository.sumAllSuccessfulAmount();
        return new AdminStatsResponse(totalMerchants, total, successful, pending, failed, totalSuccessfulAmount);
    }
}
