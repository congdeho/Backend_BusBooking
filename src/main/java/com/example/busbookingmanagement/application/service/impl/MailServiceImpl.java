package com.example.busbookingmanagement.application.service.impl;

import com.example.busbookingmanagement.domain.model.Booking;
import com.example.busbookingmanagement.domain.model.Ticket;
import com.example.busbookingmanagement.application.service.MailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.util.HtmlUtils;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MailServiceImpl implements MailService {

    private final JavaMailSender mailSender;
    @Value("${app.mail.from:no-reply@busbooking.example}")
    private String fromAddress;

    @Override
    public void sendPaymentConfirmation(String toEmail, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(toEmail);
        message.setSubject(subject);
        message.setText(body);
        sendAfterCommit(() -> mailSender.send(message));
    }

    @Override
    public void sendBookingEmail(Booking booking) {
        // No reflection/unchecked casts: if caller wants tickets, use the sendBookingEmail(Booking, List<Ticket>) overload
        sendBookingEmail(booking, List.of());
    }

    @Override
    public void sendBookingEmail(Booking booking, List<Ticket> tickets) {
        if (booking == null) return;
        String to = booking.getUser() != null ? booking.getUser().getEmail() : null;
        if (to == null || to.isBlank()) {
            log.warn("Booking {} has no email recipient", booking.getBookingId());
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setTo(to);
            helper.setSubject("[BusBooking] Vé điện tử " + bookingReference(booking));
            helper.setFrom(fromAddress);

            String html = buildHtmlForBooking(booking, tickets);
            helper.setText(html, true);

            int idx = 1;
            for (Ticket ticket : tickets) {
                String cid = "qrcode-" + idx++;
                String base64 = ticket.getQrCode();
                if (base64 == null || base64.isBlank()) continue;
                byte[] png = Base64.getDecoder().decode(base64);
                helper.addInline(cid, new ByteArrayResource(png), "image/png");
                helper.addAttachment("QR-" + (idx - 1) + ".png", new ByteArrayResource(png), "image/png");
            }

            sendAfterCommit(() -> mailSender.send(message));
        } catch (MessagingException | IllegalArgumentException | MailException ex) {
            log.warn("Không thể soạn email vé cho booking {} ({})", booking.getBookingId(), ex.getClass().getSimpleName());
        }
    }

    private void sendAfterCommit(Runnable send) {
        Runnable deliver = () -> {
            try {
                send.run();
            } catch (MailException ex) {
                log.warn("Không thể gửi email BusBooking ({})", ex.getClass().getSimpleName());
            }
        };
        if (TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() { deliver.run(); }
            });
        } else {
            deliver.run();
        }
    }

    private String bookingReference(Booking booking) {
        return booking.getBookingCode() == null ? String.valueOf(booking.getBookingId()) : booking.getBookingCode();
    }

    private String escape(String value) {
        return value == null ? "—" : HtmlUtils.htmlEscape(value);
    }

    private String buildHtmlForBooking(Booking booking, List<Ticket> tickets) {
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        StringBuilder sb = new StringBuilder();
        sb.append("<html><body style=\"font-family:Arial,Helvetica,sans-serif\">\n");
        sb.append("<h2>Vé điện tử BusBooking</h2>\n");
        sb.append("<p><strong>Mã đặt vé:</strong> " + escape(bookingReference(booking)) + "</p>\n");
        if (booking.getUser() != null) {
            sb.append("<p><strong>Hành khách:</strong> " + escape(booking.getUser().getFullName()) + "</p>\n");
        }
        if (booking.getSchedule() != null && booking.getSchedule().getRoute() != null) {
            sb.append("<p><strong>Tuyến:</strong> " + escape(booking.getSchedule().getRoute().getStartPoint()) + " → " + escape(booking.getSchedule().getRoute().getEndPoint()) + "</p>\n");
            sb.append("<p><strong>Khởi hành:</strong> " + (booking.getSchedule().getDepartureTime() != null ? booking.getSchedule().getDepartureTime().format(dtf) : "") + "</p>\n");
        }

        sb.append("<hr/>\n");

        int idx = 1;
        for (Ticket ticket : tickets) {
            sb.append("<div style=\"margin-bottom:16px;\">\n");
            sb.append("<p><strong>Mã vé:</strong> ").append(escape(ticket.getTicketCode()))
                    .append(" | Ghế: ").append(ticket.getSeat() == null ? "—" : escape(ticket.getSeat().getSeatNumber()))
                    .append("</p>\n");
            if (ticket.getQrCode() != null && !ticket.getQrCode().isBlank()) {
                sb.append("<p><img src=\"cid:qrcode-" + idx + "\" alt=\"Mã QR lên xe\" style=\"width:160px;height:160px;\"/></p>\n");
            }
            sb.append("</div>\n");
            idx++;
        }

        if (tickets.isEmpty()) {
            sb.append("<p><em>Chưa có chi tiết vé đính kèm. Vui lòng liên hệ hỗ trợ.</em></p>\n");
        }

        sb.append("<p>Cảm ơn bạn đã đặt vé với BusBooking.</p>\n");
        sb.append("</body></html>");
        return sb.toString();
    }
}
