package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.admin.AdminReportSummary;
import com.example.busbookingmanagement.application.port.out.AdminReportPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class AdminReportService {
    private final AdminReportPort port;
    @Transactional(readOnly=true) public AdminReportSummary summary(){AdminDepotAccess.requireGlobal();return port.summary();}
}
