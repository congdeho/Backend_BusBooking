package com.example.busbookingmanagement.presentation.rest;

import com.example.busbookingmanagement.application.dto.request.PaymentCreateRequest;
import com.example.busbookingmanagement.application.dto.request.VnPayCheckoutRequest;
import com.example.busbookingmanagement.application.dto.response.PaymentResponse;
import com.example.busbookingmanagement.application.dto.response.VnPayCheckoutResponse;
import com.example.busbookingmanagement.application.dto.response.VnPayConfirmationResponse;
import com.example.busbookingmanagement.application.dto.response.VnPayIpnResponse;
import com.example.busbookingmanagement.application.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {
    private final PaymentService paymentService;

    @Operation(summary = "Tạo giao dịch thanh toán cho booking")
    @PostMapping("/create")
    public ResponseEntity<PaymentResponse> createPayment(@Valid @RequestBody PaymentCreateRequest request) {
        return ResponseEntity.ok(paymentService.createPayment(request));
    }

    @Operation(summary = "Lấy giao dịch thanh toán mới nhất của booking")
    @GetMapping("/status/{bookingId}")
    public ResponseEntity<PaymentResponse> getPaymentStatus(@PathVariable Long bookingId) {
        return ResponseEntity.ok(paymentService.getPaymentStatus(bookingId));
    }

    @Operation(summary = "Tạo URL thanh toán VNPay đã ký")
    @PostMapping("/checkout")
    public ResponseEntity<VnPayCheckoutResponse> checkout(
            @Valid @RequestBody VnPayCheckoutRequest request,
            HttpServletRequest servletRequest) {
        String forwarded = servletRequest.getHeader("X-Forwarded-For");
        String clientIp = forwarded == null ? servletRequest.getRemoteAddr() : forwarded;
        return ResponseEntity.ok(paymentService.createPaymentUrl(request, clientIp));
    }

    @Operation(summary = "Đọc trạng thái thanh toán khi trình duyệt quay về từ VNPay",
            description = "Kiểm tra chữ ký Return URL. Chỉ profile demo local cho phép xác nhận giao dịch từ Return URL.")
    @PostMapping(path = "/vnpay/confirm", consumes = "application/x-www-form-urlencoded")
    public ResponseEntity<VnPayConfirmationResponse> vnpayConfirm(@RequestParam Map<String, String> allParams) {
        return ResponseEntity.ok(paymentService.processVnPayReturn(allParams));
    }

    @Operation(summary = "VNPay IPN server-to-server")
    @GetMapping("/vnpay/ipn")
    public ResponseEntity<VnPayIpnResponse> vnpayIpn(@RequestParam Map<String, String> allParams) {
        return ResponseEntity.ok(paymentService.processVnPayIpn(allParams));
    }
}
