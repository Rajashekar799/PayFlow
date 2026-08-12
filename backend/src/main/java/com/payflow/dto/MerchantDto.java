package com.payflow.dto;

import com.payflow.entity.Role;
import com.payflow.entity.UserStatus;

import java.time.Instant;

public record MerchantDto(
        Long id,
        String businessName,
        String name,
        String email,
        String mobile,
        Role role,
        UserStatus status,
        Instant createdAt
) {
}
