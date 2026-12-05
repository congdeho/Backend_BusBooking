package com.example.busbookingmanagement.application.service;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class TicketQrServiceTest {
    private final TicketQrService service = new TicketQrService(null, "test-secret-at-least-32-bytes-long");

    @Test void verifiesUntamperedPayload() {
        String payload=service.createSignedPayload("TK-001","nonce001",Instant.now().plusSeconds(60).getEpochSecond());
        TicketQrService.VerifiedQr result=service.verify(payload);
        assertEquals("TK-001",result.ticketCode());
        assertEquals("nonce001",result.nonce());
    }

    @Test void rejectsTamperedPayload() {
        String payload=service.createSignedPayload("TK-001","nonce001",Instant.now().plusSeconds(60).getEpochSecond());
        assertThrows(IllegalArgumentException.class,()->service.verify(payload.replace("TK-001","TK-999")));
    }

    @Test void rejectsExpiredPayload() {
        String payload=service.createSignedPayload("TK-001","nonce001",Instant.now().minusSeconds(1).getEpochSecond());
        assertThrows(IllegalArgumentException.class,()->service.verify(payload));
    }
}
