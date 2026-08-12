package com.payflow.dto;

import com.payflow.entity.Role;
import com.payflow.entity.UserStatus;

public record UserDto(
        Long id,
        String name,
        String email,
        String mobile,
        String businessName,
        Role role,
        UserStatus status
) {
}
