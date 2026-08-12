package com.payflow.service;

import com.payflow.dto.AuthResponse;
import com.payflow.dto.LoginRequest;
import com.payflow.dto.RegisterRequest;
import com.payflow.dto.UserDto;
import com.payflow.entity.Role;
import com.payflow.entity.User;
import com.payflow.entity.UserStatus;
import com.payflow.exception.ApiException;
import com.payflow.exception.DuplicateResourceException;
import com.payflow.mapper.UserMapper;
import com.payflow.repository.UserRepository;
import com.payflow.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserMapper userMapper;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       UserMapper userMapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email().toLowerCase().trim())) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }
        User user = User.builder()
                .businessName(request.businessName().trim())
                .name(request.name().trim())
                .email(request.email().toLowerCase().trim())
                .mobile(request.mobile().trim())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(Role.MERCHANT)
                .status(UserStatus.ACTIVE)
                .build();
        user = userRepository.save(user);
        log.info("New merchant registered id={} email={}", user.getId(), user.getEmail());
        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email().toLowerCase().trim())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_INACTIVE",
                    "This account is inactive. Contact support.");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        log.info("User logged in id={} email={} role={}", user.getId(), user.getEmail(), user.getRole());
        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public UserDto me(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "User not found."));
        return userMapper.toDto(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        String token = jwtService.generateToken(user.getId(), user.getRole().name());
        return AuthResponse.builder()
                .accessToken(token)
                .user(userMapper.toDto(user))
                .build();
    }
}
