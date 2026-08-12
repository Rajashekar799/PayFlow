package com.payflow.mapper;

import com.payflow.dto.MerchantDto;
import com.payflow.dto.UserDto;
import com.payflow.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserDto toDto(User user) {
        return new UserDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getMobile(),
                user.getBusinessName(),
                user.getRole(),
                user.getStatus()
        );
    }

    public MerchantDto toMerchantDto(User user) {
        return new MerchantDto(
                user.getId(),
                user.getBusinessName(),
                user.getName(),
                user.getEmail(),
                user.getMobile(),
                user.getRole(),
                user.getStatus(),
                user.getCreatedAt()
        );
    }
}
