package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.domain.model.Booking;
import com.example.busbookingmanagement.domain.model.Ticket;

import java.util.List;

public interface MailService {
    void sendPaymentConfirmation(String toEmail, String subject, String body);

    /**
     * Send booking/ticket email with HTML e-ticket and embedded QR code (Base64 stored in Ticket.qrCode).
     * This is best-effort and must not throw on failure (should be logged internally).
     */
    void sendBookingEmail(Booking booking);

    /**
     * Send booking email and include provided tickets (useful when booking doesn't expose tickets relation).
     */
    void sendBookingEmail(Booking booking, List<Ticket> tickets);
}
