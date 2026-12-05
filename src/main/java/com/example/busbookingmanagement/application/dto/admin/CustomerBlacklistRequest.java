package com.example.busbookingmanagement.application.dto.admin;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
public record CustomerBlacklistRequest(boolean blacklisted, @Size(max=500) String reason, LocalDate until) {
    @AssertTrue(message="Phải nhập lý do khi đưa khách hàng vào blacklist") public boolean hasReason() { return !blacklisted || (reason != null && !reason.isBlank()); }
}
