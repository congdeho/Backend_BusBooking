package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.dto.admin.AdminReportSummary;
import com.example.busbookingmanagement.application.port.out.AdminReportPort;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.infrastructure.persistence.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.*;

@Component @RequiredArgsConstructor
public class AdminReportAdapter implements AdminReportPort {
    private final PaymentRepository payments; private final BookingRepository bookings; private final TicketRepository tickets; private final ScheduleRepository schedules;
    public AdminReportSummary summary(){
        BigDecimal revenue=payments.sumSuccessfulAmount();
        List<AdminReportSummary.Breakdown> methods=payments.summarizeSuccessfulByMethod().stream().map(x->new AdminReportSummary.Breakdown(String.valueOf(x[0]),(BigDecimal)x[1],((Number)x[2]).longValue())).toList();
        List<AdminReportSummary.Breakdown> statuses=bookings.summarizeByStatus().stream().map(x->new AdminReportSummary.Breakdown(String.valueOf(x[0]),BigDecimal.valueOf(((Number)x[1]).doubleValue()),((Number)x[2]).longValue())).toList();
        long activeTrips=schedules.count((r,c,b)->r.get("status").in(Schedule.Status.OPEN_FOR_SALE,Schedule.Status.BOARDING,Schedule.Status.DEPARTED));
        return new AdminReportSummary(revenue,bookings.count(),tickets.count(),bookings.countByStatus(Booking.Status.CANCELLED),activeTrips,methods,statuses);
    }
}
