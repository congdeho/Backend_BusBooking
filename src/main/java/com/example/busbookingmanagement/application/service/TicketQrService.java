package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.domain.model.Ticket;
import com.example.busbookingmanagement.infrastructure.persistence.repository.TicketRepository;
import com.example.busbookingmanagement.infrastructure.integration.qrcode.QRCodeGenerator;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import java.io.IOException;
import java.util.Base64;
import java.util.Optional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
public class TicketQrService {

    private final TicketRepository ticketRepository;
    private final byte[] secret;

    public TicketQrService(TicketRepository ticketRepository,
                           @Value("${app.ticket.qr-secret:${app.jwt.secret}}") String secret) {
        this.ticketRepository = ticketRepository;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Generate a QR for the ticket identified by ticketId. The QR encodes the booking code or a verification URL.
     * Saves Base64 PNG string into ticket.qrCode and persists.
     */
    public Optional<Ticket> generateAndSaveQrForTicket(Long ticketId, String qrContent) {
        Optional<Ticket> tOpt = ticketRepository.findById(ticketId);
        if (tOpt.isEmpty()) return Optional.empty();
        Ticket ticket = tOpt.get();
        try {
            if (ticket.getTicketCode() == null) ticket.setTicketCode("TK-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
            if (ticket.getQrNonce() == null) ticket.setQrNonce(UUID.randomUUID().toString().replace("-", ""));
            long expiresAt = ticket.getBooking().getSchedule().getArrivalTime().plusDays(1).toEpochSecond(ZoneOffset.UTC);
            String payload = createSignedPayload(ticket.getTicketCode(), ticket.getQrNonce(), expiresAt);
            byte[] png = QRCodeGenerator.generateQRCodePng(payload, 300, 300);
            String base64 = Base64.getEncoder().encodeToString(png);
            ticket.setQrCode(base64);
            ticket.setQrPayload(payload);
            ticketRepository.save(ticket);
            return Optional.of(ticket);
        } catch (Exception e) {
            // catch generic Exception to avoid compile issues if ZXing types are not available in the toolchain
            throw new RuntimeException("Failed to generate QR code", e);
        }
    }

    public VerifiedQr verify(String payload) {
        if (payload == null) throw new IllegalArgumentException("QR payload is required");
        String[] parts = payload.split("\\.", 4);
        if (parts.length != 4) throw new IllegalArgumentException("QR payload is invalid");
        String unsigned = parts[0] + "." + parts[1] + "." + parts[2];
        if (!MessageDigest.isEqual(sign(unsigned).getBytes(StandardCharsets.US_ASCII), parts[3].getBytes(StandardCharsets.US_ASCII)))
            throw new IllegalArgumentException("QR signature is invalid");
        long expiresAt;
        try { expiresAt = Long.parseLong(parts[2]); } catch (NumberFormatException ex) { throw new IllegalArgumentException("QR expiry is invalid"); }
        if (java.time.Instant.now().getEpochSecond() > expiresAt) throw new IllegalArgumentException("QR has expired");
        return new VerifiedQr(parts[0], parts[1], expiresAt);
    }

    String createSignedPayload(String ticketCode, String nonce, long expiresAt) {
        String unsigned = ticketCode + "." + nonce + "." + expiresAt;
        return unsigned + "." + sign(unsigned);
    }

    private String sign(String content) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) { throw new IllegalStateException("Cannot sign ticket QR", ex); }
    }

    public record VerifiedQr(String ticketCode, String nonce, long expiresAt) {}
}
