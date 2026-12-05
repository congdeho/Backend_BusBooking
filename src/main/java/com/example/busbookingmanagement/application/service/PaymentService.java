package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.request.PaymentCreateRequest;
import com.example.busbookingmanagement.application.dto.request.VnPayCheckoutRequest;
import com.example.busbookingmanagement.application.dto.response.PaymentResponse;
import com.example.busbookingmanagement.application.dto.response.VnPayCheckoutResponse;
import com.example.busbookingmanagement.application.dto.response.VnPayConfirmationResponse;
import com.example.busbookingmanagement.application.dto.response.VnPayIpnResponse;

import java.util.Map;

public interface PaymentService {
    PaymentResponse createPayment(PaymentCreateRequest request);

    PaymentResponse getPaymentStatus(Long bookingId);

    VnPayCheckoutResponse createPaymentUrl(VnPayCheckoutRequest request, String clientIp);

    VnPayConfirmationResponse processVnPayReturn(Map<String, String> vnpParams);

    VnPayIpnResponse processVnPayIpn(Map<String, String> vnpParams);
}
