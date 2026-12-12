package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.exception.*;
import com.example.busbookingmanagement.application.port.out.*;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.domain.model.enums.BusStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service @RequiredArgsConstructor
public class AdminMaintenanceService {
    private final MaintenanceStore store;
    private final AdminFleetStore fleetStore;
    private final AuditPort auditPort;

    @Transactional(readOnly=true)
    public PageResult<MaintenanceWorkOrderResponse> search(String q, MaintenanceWorkOrder.Status status, Long busId, PageQuery pq) {
        var result=store.search(q,status,busId,pq);
        return new PageResult<>(result.content().stream().map(this::response).toList(),result.page(),result.size(),result.totalElements(),result.totalPages());
    }
    @Transactional
    public MaintenanceWorkOrderResponse create(MaintenanceWorkOrderRequest r) {
        Bus bus=fleetStore.find(r.busId()).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy xe"));
        AdminDepotAccess.require(bus.getCurrentDepot());
        Vendor vendor=r.vendorId()==null?null:store.findVendor(r.vendorId()).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy nhà cung cấp"));
        String code="MWO-"+LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase();
        var saved=store.save(MaintenanceWorkOrder.builder().code(code).bus(bus).vendor(vendor).type(r.type()).status(MaintenanceWorkOrder.Status.DRAFT)
                .description(r.description().trim()).scheduledAt(r.scheduledAt()).odometerKm(r.odometerKm()).totalCost(r.totalCost()==null?BigDecimal.ZERO:r.totalCost()).build());
        auditPort.record("maintenance.create","MaintenanceWorkOrder",saved.getWorkOrderId().toString(),"code="+code);
        return response(saved);
    }
    @Transactional
    public MaintenanceWorkOrderResponse transition(Long id, MaintenanceWorkOrder.Status target, String reason) {
        var order=store.find(id).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy phiếu bảo trì"));
        AdminDepotAccess.require(order.getBus().getCurrentDepot());
        if (!allowed(order.getStatus(),target)) throw new ConflictException("Không thể chuyển từ "+order.getStatus()+" sang "+target);
        Instant now=Instant.now();
        if(target==MaintenanceWorkOrder.Status.IN_PROGRESS){ order.setStartedAt(now); order.getBus().setStatus(BusStatus.MAINTENANCE); fleetStore.save(order.getBus()); }
        if(target==MaintenanceWorkOrder.Status.COMPLETED){
            order.setCompletedAt(now);
            if(order.getOdometerKm()!=null) order.getBus().setOdometerKm(Math.max(order.getBus().getOdometerKm()==null?0:order.getBus().getOdometerKm(),order.getOdometerKm()));
        }
        order.setStatus(target); var saved=store.save(order);
        if ((target==MaintenanceWorkOrder.Status.COMPLETED || target==MaintenanceWorkOrder.Status.CANCELLED)
                && order.getBus().getStatus()==BusStatus.MAINTENANCE
                && !store.hasOtherInProgressWorkOrder(order.getBus().getBusId(), id)) {
            order.getBus().setStatus(BusStatus.ACTIVE);
            fleetStore.save(order.getBus());
        }
        auditPort.record("maintenance.status.change","MaintenanceWorkOrder",id.toString(),"status="+target+";reason="+(reason==null?"":reason.replaceAll("[\\r\\n]"," ")));
        return response(saved);
    }
    private boolean allowed(MaintenanceWorkOrder.Status from, MaintenanceWorkOrder.Status to){ return switch(from){case DRAFT->to==MaintenanceWorkOrder.Status.SCHEDULED||to==MaintenanceWorkOrder.Status.CANCELLED; case SCHEDULED->to==MaintenanceWorkOrder.Status.IN_PROGRESS||to==MaintenanceWorkOrder.Status.CANCELLED; case IN_PROGRESS->to==MaintenanceWorkOrder.Status.COMPLETED||to==MaintenanceWorkOrder.Status.CANCELLED; default->false;}; }
    private MaintenanceWorkOrderResponse response(MaintenanceWorkOrder o){return new MaintenanceWorkOrderResponse(o.getWorkOrderId(),o.getCode(),o.getBus().getBusId(),o.getBus().getLicensePlate(),o.getVendor()==null?null:o.getVendor().getVendorId(),o.getVendor()==null?null:o.getVendor().getName(),o.getType(),o.getStatus(),o.getDescription(),o.getScheduledAt(),o.getStartedAt(),o.getCompletedAt(),o.getOdometerKm(),o.getTotalCost(),o.getVersion());}
}
