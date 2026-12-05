package com.example.busbookingmanagement.application.dto.admin;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record RefundRequest(@NotNull Long paymentId, @NotNull @DecimalMin("0.01") BigDecimal amount,
                            @NotBlank @Size(max=500) String reason) { }
