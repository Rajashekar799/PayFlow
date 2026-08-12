package com.payflow.config;

import com.payflow.entity.Role;
import com.payflow.entity.User;
import com.payflow.entity.UserStatus;
import com.payflow.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds demo accounts for local development (enabled via payflow.seed.enabled).
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    public static final String DEMO_MERCHANT_EMAIL = "merchant@payflow.dev";
    public static final String DEMO_ADMIN_EMAIL = "admin@payflow.dev";

    private final AppProperties appProperties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(AppProperties appProperties, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.appProperties = appProperties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!appProperties.seed().enabled()) {
            return;
        }
        createDemoUser(DEMO_MERCHANT_EMAIL, "Demo Merchant", "ABC Services",
                appProperties.seed().demoMerchantPassword(), Role.MERCHANT);
        createDemoUser(DEMO_ADMIN_EMAIL, "Demo Admin", "PayFlow Admin",
                appProperties.seed().demoAdminPassword(), Role.ADMIN);
    }

    private void createDemoUser(String email, String name, String businessName, String password, Role role) {
        if (userRepository.existsByEmail(email)) {
            return;
        }
        User user = User.builder()
                .name(name)
                .email(email)
                .mobile("+919000000000")
                .businessName(businessName)
                .passwordHash(passwordEncoder.encode(password))
                .role(role)
                .status(UserStatus.ACTIVE)
                .build();
        userRepository.save(user);
        log.info("Seeded demo {} user: {} (business: {})", role, email, businessName);
    }
}
