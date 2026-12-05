package com.example.busbookingmanagement.application.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record VnPayCheckoutRequest(
        @NotNull Long bookingId,
        @Pattern(regexp = "vn|en", message = "locale chỉ nhận vn hoặc en") String locale,
        @Pattern(regexp = "[A-Za-z0-9_-]{1,30}", message = "bankCode không hợp lệ") String bankCode
) {
}
