package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.exception.*;
import com.example.busbookingmanagement.application.port.out.*;
import com.example.busbookingmanagement.domain.model.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service @RequiredArgsConstructor
public class AdminDriverService {
    private final AdminDriverStore store;
    private final DepotStore depotStore;
    private final AuditPort auditPort;

    @Transactional(readOnly=true)
    public PageResult<AdminDriverResponse> search(String q, Driver.Status status, Long depotId, PageQuery pageQuery){var p=store.searchDrivers(q,status,depotId,pageQuery);return new PageResult<>(p.content().stream().map(this::response).toList(),p.page(),p.size(),p.totalElements(),p.totalPages());}
    @Transactional(readOnly=true)
    public AdminDriverResponse get(Long id){return response(find(id));}
    @Transactional
    public AdminDriverResponse create(AdminDriverRequest r){validate(r,null);Driver d=new Driver();apply(d,r);d=store.saveDriver(d);auditPort.record("driver.create","Driver",d.getDriverId().toString(),"license="+safe(d.getLicenseNumber()));return response(d);}
    @Transactional
    public AdminDriverResponse update(Long id,AdminDriverRequest r){Driver d=find(id);validate(r,id);apply(d,r);d=store.saveDriver(d);auditPort.record("driver.update","Driver",id.toString(),"status="+d.getStatus());return response(d);}

    @Transactional(readOnly=true)
    public PageResult<DriverShiftResponse> shifts(Long driverId,Long depotId,Instant from,Instant to,PageQuery pq){var p=store.searchShifts(driverId,depotId,from,to,pq);return new PageResult<>(p.content().stream().map(this::shiftResponse).toList(),p.page(),p.size(),p.totalElements(),p.totalPages());}
    @Transactional
    public DriverShiftResponse createShift(DriverShiftRequest r){if(!r.endsAt().isAfter(r.startsAt()))throw new ConflictException("Thời gian kết thúc phải sau thời gian bắt đầu");Driver d=find(r.driverId());assertEligible(d,r.startsAt());if(store.shiftConflict(d.getDriverId(),r.startsAt(),r.endsAt()))throw new ConflictException("Ca làm bị trùng với lịch hiện có");ZoneId zone=ZoneId.of("Asia/Ho_Chi_Minh");if(store.leaveConflict(d.getDriverId(),r.startsAt().atZone(zone).toLocalDate(),r.endsAt().atZone(zone).toLocalDate()))throw new ConflictException("Tài xế có lịch nghỉ trong thời gian này");Depot depot=r.depotId()==null?d.getPrimaryDepot():depotStore.findById(r.depotId()).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy bãi"));AdminDepotAccess.require(depot);var s=store.saveShift(DriverShift.builder().driver(d).depot(depot).startsAt(r.startsAt()).endsAt(r.endsAt()).status(DriverShift.Status.PLANNED).note(r.note()).build());auditPort.record("driver.shift.create","DriverShift",s.getDriverShiftId().toString(),"driverId="+d.getDriverId());return shiftResponse(s);}
    @Transactional
    public DriverShiftResponse transitionShift(Long id,DriverShift.Status target,String reason){DriverShift s=store.findShift(id).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy ca làm"));AdminDepotAccess.require(s.getDepot());boolean allowed=s.getStatus()==DriverShift.Status.PLANNED&&(target==DriverShift.Status.CONFIRMED||target==DriverShift.Status.CANCELLED)||s.getStatus()==DriverShift.Status.CONFIRMED&&(target==DriverShift.Status.COMPLETED||target==DriverShift.Status.CANCELLED);if(!allowed)throw new ConflictException("Chuyển trạng thái ca làm không hợp lệ");s.setStatus(target);s=store.saveShift(s);auditPort.record("driver.shift.status","DriverShift",id.toString(),"status="+target+";reason="+safe(reason));return shiftResponse(s);}

    @Transactional(readOnly=true)
    public PageResult<DriverLeaveResponse> leaves(Long driverId,DriverLeave.Status status,PageQuery pq){var p=store.searchLeaves(driverId,status,pq);return new PageResult<>(p.content().stream().map(this::leaveResponse).toList(),p.page(),p.size(),p.totalElements(),p.totalPages());}
    @Transactional
    public DriverLeaveResponse createLeave(DriverLeaveRequest r){if(r.toDate().isBefore(r.fromDate()))throw new ConflictException("Ngày kết thúc nghỉ phải từ ngày bắt đầu trở đi");Driver d=find(r.driverId());if(store.leaveConflict(d.getDriverId(),r.fromDate(),r.toDate()))throw new ConflictException("Khoảng nghỉ bị trùng với yêu cầu hiện có");var l=store.saveLeave(DriverLeave.builder().driver(d).fromDate(r.fromDate()).toDate(r.toDate()).reason(r.reason().trim()).status(DriverLeave.Status.PENDING).build());auditPort.record("driver.leave.create","DriverLeave",l.getDriverLeaveId().toString(),"driverId="+d.getDriverId());return leaveResponse(l);}
    @Transactional
    public DriverLeaveResponse transitionLeave(Long id,DriverLeave.Status target,String reason){DriverLeave l=store.findLeave(id).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy yêu cầu nghỉ"));AdminDepotAccess.require(l.getDriver().getPrimaryDepot());boolean allowed=l.getStatus()==DriverLeave.Status.PENDING&&(target==DriverLeave.Status.APPROVED||target==DriverLeave.Status.REJECTED||target==DriverLeave.Status.CANCELLED)||l.getStatus()==DriverLeave.Status.APPROVED&&target==DriverLeave.Status.CANCELLED;if(!allowed)throw new ConflictException("Chuyển trạng thái nghỉ phép không hợp lệ");l.setStatus(target);l=store.saveLeave(l);auditPort.record("driver.leave.status","DriverLeave",id.toString(),"status="+target+";reason="+safe(reason));return leaveResponse(l);}

    private void validate(AdminDriverRequest r,Long id){if(store.licenseExists(r.licenseNumber().trim(),id))throw new ConflictException("Số giấy phép lái xe đã tồn tại");}
    private Driver find(Long id){
        Driver driver=store.findDriver(id).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy tài xế"));
        AdminDepotAccess.require(driver.getPrimaryDepot());
        return driver;
    }
    private void apply(Driver d,AdminDriverRequest r){d.setFullName(r.fullName().trim());d.setPhone(r.phone());d.setEmail(r.email());d.setLicenseNumber(r.licenseNumber().trim());d.setLicenseClass(r.licenseClass().trim());d.setLicenseExpiry(r.licenseExpiry());d.setStatus(r.status());Depot depot=r.primaryDepotId()==null?null:depotStore.findById(r.primaryDepotId()).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy bãi"));AdminDepotAccess.require(depot);d.setPrimaryDepot(depot);}
    private void assertEligible(Driver d,Instant startsAt){if(d.getStatus()!=Driver.Status.ACTIVE)throw new ConflictException("Tài xế không ở trạng thái sẵn sàng");LocalDate date=startsAt.atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toLocalDate();if(d.getLicenseExpiry()==null||d.getLicenseExpiry().isBefore(date))throw new ConflictException("Giấy phép lái xe đã hết hạn tại thời điểm ca làm");}
    private AdminDriverResponse response(Driver d){List<String>alerts=new ArrayList<>();if(d.getLicenseExpiry()!=null){long days=ChronoUnit.DAYS.between(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")),d.getLicenseExpiry());if(days<0)alerts.add("GPLX đã hết hạn");else if(days<=30)alerts.add("GPLX hết hạn trong "+days+" ngày");}return new AdminDriverResponse(d.getDriverId(),d.getFullName(),d.getPhone(),d.getEmail(),d.getLicenseNumber(),d.getLicenseClass(),d.getLicenseExpiry(),d.getPrimaryDepot()==null?null:d.getPrimaryDepot().getDepotId(),d.getPrimaryDepot()==null?null:d.getPrimaryDepot().getName(),d.getStatus(),alerts,d.getVersion());}
    private DriverShiftResponse shiftResponse(DriverShift s){return new DriverShiftResponse(s.getDriverShiftId(),s.getDriver().getDriverId(),s.getDriver().getFullName(),s.getDepot()==null?null:s.getDepot().getDepotId(),s.getDepot()==null?null:s.getDepot().getName(),s.getStartsAt(),s.getEndsAt(),s.getStatus(),s.getNote(),s.getVersion());}
    private DriverLeaveResponse leaveResponse(DriverLeave l){return new DriverLeaveResponse(l.getDriverLeaveId(),l.getDriver().getDriverId(),l.getDriver().getFullName(),l.getFromDate(),l.getToDate(),l.getReason(),l.getStatus(),l.getVersion());}
    private String safe(String value){return value==null?"":value.replaceAll("[\\r\\n]"," ");}
}
