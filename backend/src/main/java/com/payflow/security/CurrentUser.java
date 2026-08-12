package com.payflow.security;

import com.payflow.entity.User;
import com.payflow.exception.ResourceNotFoundException;
import com.payflow.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

/**
 * Resolves the authenticated user from the security context. The principal's
 * username is the user's email.
 */
@Component
public class CurrentUser {

    private final UserRepository userRepository;

    public CurrentUser(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserDetails details)) {
            throw new ResourceNotFoundException("Authenticated user not found.");
        }
        return userRepository.findByEmail(details.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
    }

    public Long id() {
        return get().getId();
    }
}
