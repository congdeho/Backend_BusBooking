package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.Refund;
import jakarta.validation.constraints.*;

public record RefundDecisionRequest(@NotNull Refund.Status status, @NotBlank @Size(max=500) String note,
                                    Long version) { }
