package com.example.busbookingmanagement.infrastructure.config;

import com.example.busbookingmanagement.application.service.TicketQrService;
import com.example.busbookingmanagement.domain.model.Ticket;
import com.example.busbookingmanagement.infrastructure.persistence.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Completes the SQL demo data with runtime-signed QR codes.
 *
 * <p>The QR signature depends on the active environment secret, so it must not
 * be hard-coded in the seed SQL. This runner is limited to the mysql-demo
 * profile and only fills missing QR data for issued demo tickets.</p>
 */
@Slf4j
@Component
@Profile("mysql-demo")
@RequiredArgsConstructor
public class MySqlDemoTicketQrInitializer implements ApplicationRunner {

    private static final String DEMO_TICKET_PREFIX = "DEMO-TK-";

    private final TicketRepository ticketRepository;
    private final TicketQrService ticketQrService;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var tickets = ticketRepository.findByTicketCodeStartingWithAndStatusAndQrPayloadIsNull(
                DEMO_TICKET_PREFIX,
                Ticket.Status.ISSUED
        );

        tickets.forEach(ticket -> ticketQrService.generateAndSaveQrForTicket(ticket.getTicketId(), null));

        if (!tickets.isEmpty()) {
            log.info("Generated signed QR codes for {} issued demo tickets", tickets.size());
        }
    }
}
