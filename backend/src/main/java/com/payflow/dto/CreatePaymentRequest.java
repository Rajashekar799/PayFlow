package com.payflow.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreatePaymentRequest(
        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        @Max(value = 10_000_000, message = "Amount is too large")
        BigDecimal amount,

        @NotBlank(message = "Currency is required")
        @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a 3-letter ISO code")
        String currency,

        @NotBlank(message = "Customer name is required")
        @Size(max = 120, message = "Customer name must be at most 120 characters")
        String customerName,

        @Email(message = "Customer email must be valid")
        @Size(max = 190, message = "Customer email must be at most 190 characters")
        String customerEmail,

        @Pattern(regexp = "^[0-9+\\-() ]{7,20}$", message = "Customer mobile must be 7-20 digits and may include +, -, () or spaces")
        String customerMobile,

        @Size(max = 500, message = "Description must be at most 500 characters")
        String description
) {
}
