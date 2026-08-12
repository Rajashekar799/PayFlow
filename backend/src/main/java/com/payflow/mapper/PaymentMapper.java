package com.payflow.mapper;

import com.payflow.config.AppProperties;
import com.payflow.dto.PaymentResponse;
import com.payflow.entity.Payment;
import org.springframework.stereotype.Component;

@Component
public class PaymentMapper {

    private final AppProperties appProperties;

    public PaymentMapper(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getPaymentReference(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getCustomerName(),
                payment.getCustomerEmail(),
                payment.getCustomerMobile(),
                payment.getDescription(),
                payment.getStatus(),
                payment.getGatewayTransactionId(),
                payment.getPaymentMethod(),
                payment.getCreatedAt(),
                payment.getUpdatedAt(),
                payment.getCompletedAt(),
                appProperties.frontendBaseUrl() + "/pay/" + payment.getPaymentReference()
        );
    }
}
