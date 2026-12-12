package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.port.out.*;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.domain.model.enums.BusStatus;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class AdminMaintenanceServiceTest {
    @Test
    void completingLastActiveOrderReturnsBusToService() {
        Bus bus=Bus.builder().busId(7L).licensePlate("51A-12345").totalSeats(40).odometerKm(1000L).status(BusStatus.MAINTENANCE).build();
        MaintenanceWorkOrder order=MaintenanceWorkOrder.builder().workOrderId(3L).code("MWO-3").bus(bus).type(MaintenanceWorkOrder.Type.REPAIR).status(MaintenanceWorkOrder.Status.IN_PROGRESS).description("Phanh").odometerKm(1200L).build();
        FakeMaintenanceStore maintenance=new FakeMaintenanceStore(order,false);
        FakeFleetStore fleet=new FakeFleetStore(bus);
        AdminMaintenanceService service=new AdminMaintenanceService(maintenance,fleet,new NoopAudit());

        service.transition(3L,MaintenanceWorkOrder.Status.COMPLETED,"Đã nghiệm thu");

        assertEquals(BusStatus.ACTIVE,bus.getStatus());
        assertEquals(1200L,bus.getOdometerKm());
        assertEquals(MaintenanceWorkOrder.Status.COMPLETED,order.getStatus());
    }

    @Test
    void completingOneOrderKeepsBusInMaintenanceWhenAnotherIsRunning() {
        Bus bus=Bus.builder().busId(7L).licensePlate("51A-12345").totalSeats(40).status(BusStatus.MAINTENANCE).build();
        MaintenanceWorkOrder order=MaintenanceWorkOrder.builder().workOrderId(3L).code("MWO-3").bus(bus).type(MaintenanceWorkOrder.Type.REPAIR).status(MaintenanceWorkOrder.Status.IN_PROGRESS).description("Phanh").build();
        AdminMaintenanceService service=new AdminMaintenanceService(new FakeMaintenanceStore(order,true),new FakeFleetStore(bus),new NoopAudit());

        service.transition(3L,MaintenanceWorkOrder.Status.COMPLETED,null);

        assertEquals(BusStatus.MAINTENANCE,bus.getStatus());
    }

    private static class FakeMaintenanceStore implements MaintenanceStore {
        private final MaintenanceWorkOrder order; private final boolean other;
        FakeMaintenanceStore(MaintenanceWorkOrder order,boolean other){this.order=order;this.other=other;}
        public PageResult<MaintenanceWorkOrder> search(String q,MaintenanceWorkOrder.Status s,Long b,PageQuery p){return new PageResult<>(List.of(order),0,20,1,1);}
        public Optional<MaintenanceWorkOrder> find(Long id){return Optional.of(order);}
        public Optional<Vendor> findVendor(Long id){return Optional.empty();}
        public boolean hasOtherInProgressWorkOrder(Long busId,Long id){return other;}
        public MaintenanceWorkOrder save(MaintenanceWorkOrder value){return value;}
    }
    private static class FakeFleetStore implements AdminFleetStore {
        @Override public Optional<Bus> findForUpdate(Long id) { return find(id); }
        private final Bus bus; FakeFleetStore(Bus bus){this.bus=bus;}
        public PageResult<Bus> search(String q,BusStatus s,Long d,PageQuery p){return new PageResult<>(List.of(bus),0,20,1,1);}
        public Optional<Bus> find(Long id){return Optional.of(bus);}
        public boolean licensePlateExists(String p,Long id){return false;}
        public Bus save(Bus value){return value;}
    }
    private static class NoopAudit implements AuditPort {
        public void record(String a,String r,String id,String d){}
        public PageResult<AuditLog> search(String a,String r,Long u,PageQuery p){return new PageResult<>(List.of(),0,20,0,0);}
    }
}
