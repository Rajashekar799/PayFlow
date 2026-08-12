package com.payflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payflow.entity.Role;
import com.payflow.entity.User;
import com.payflow.entity.UserStatus;
import com.payflow.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String createUser(String email, String password, Role role, String businessName) {
        User user = User.builder()
                .name(role == Role.ADMIN ? "Admin" : "Merchant")
                .email(email)
                .mobile("+919000000000")
                .businessName(businessName)
                .passwordHash(passwordEncoder.encode(password))
                .role(role)
                .status(UserStatus.ACTIVE)
                .build();
        return userRepository.save(user).getId().toString();
    }

    private String login(String email, String password) throws Exception {
        var result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    @Test
    void adminCanAccessSystemStatsAndMerchants() throws Exception {
        createUser("admin@sys.com", "Admin@123", Role.ADMIN, "PayFlow");
        createUser("merchant@sys.com", "Password@123", Role.MERCHANT, "ACME Ltd");

        String token = login("admin@sys.com", "Admin@123");

        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMerchants").value(1))
                .andExpect(jsonPath("$.totalTransactions").isNumber());

        mockMvc.perform(get("/api/v1/admin/merchants")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").value("merchant@sys.com"));
    }

    @Test
    void merchantCannotAccessAdminEndpoints() throws Exception {
        createUser("merchant2@sys.com", "Password@123", Role.MERCHANT, "ACME Ltd");
        String token = login("merchant2@sys.com", "Password@123");

        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
