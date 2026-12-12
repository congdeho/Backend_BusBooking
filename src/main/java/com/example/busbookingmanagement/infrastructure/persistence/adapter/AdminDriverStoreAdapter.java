package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.port.out.AdminDriverStore;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.infrastructure.persistence.repository.*;
import jakarta.persistence.criteria.Predicate;
import com.example.busbookingmanagement.application.service.AdminDepotAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Component;
import java.time.*;
import java.util.*;

@Component @RequiredArgsConstructor
public class AdminDriverStoreAdapter implements AdminDriverStore {
    private final DriverRepository drivers;
    private final DriverShiftRepository shifts;
    private final DriverLeaveRepository leaves;

    public PageResult<Driver> searchDrivers(String query, Driver.Status status, Long depotId, PageQuery pq) {
        Set<Long> scoped=AdminDepotAccess.depotIds();
        Page<Driver> page = drivers.findAll((root,cq,cb) -> {
            List<Predicate> p=new ArrayList<>();
            if(query!=null&&!query.isBlank()){String pattern="%"+query.trim().toLowerCase(Locale.ROOT)+"%"; p.add(cb.or(cb.like(cb.lower(root.get("fullName")),pattern),cb.like(cb.lower(root.get("phone")),pattern),cb.like(cb.lower(root.get("licenseNumber")),pattern)));}
            if(!scoped.isEmpty())p.add(root.get("primaryDepot").get("depotId").in(scoped));
            if(status!=null)p.add(cb.equal(root.get("status"),status));
            if(depotId!=null)p.add(cb.equal(root.get("primaryDepot").get("depotId"),depotId));
            return cb.and(p.toArray(Predicate[]::new));
        }, pageable(pq, Set.of("driverId","fullName","licenseExpiry","status"), "driverId"));
        return result(page);
    }
    public Optional<Driver> findDriver(Long id){return drivers.findById(id);}
    public boolean licenseExists(String number,Long excludingId){return drivers.findByLicenseNumber(number).filter(d->!d.getDriverId().equals(excludingId)).isPresent();}
    public Driver saveDriver(Driver driver){return drivers.save(driver);}
    public PageResult<DriverShift> searchShifts(Long driverId,Long depotId,Instant from,Instant to,PageQuery pq){
        Set<Long> scoped=AdminDepotAccess.depotIds();
        Page<DriverShift> page=shifts.findAll((root,cq,cb)->{List<Predicate> p=new ArrayList<>(); if(!scoped.isEmpty())p.add(root.get("depot").get("depotId").in(scoped)); if(driverId!=null)p.add(cb.equal(root.get("driver").get("driverId"),driverId)); if(depotId!=null)p.add(cb.equal(root.get("depot").get("depotId"),depotId)); if(from!=null)p.add(cb.greaterThanOrEqualTo(root.get("endsAt"),from)); if(to!=null)p.add(cb.lessThanOrEqualTo(root.get("startsAt"),to)); return cb.and(p.toArray(Predicate[]::new));},pageable(pq,Set.of("startsAt","endsAt","status"),"startsAt")); return result(page);
    }
    public boolean shiftConflict(Long driverId,Instant start,Instant end){return shifts.hasConflict(driverId,start,end);}
    public Optional<DriverShift> findShift(Long id){return shifts.findById(id);}
    public DriverShift saveShift(DriverShift shift){return shifts.save(shift);}
    public PageResult<DriverLeave> searchLeaves(Long driverId,DriverLeave.Status status,PageQuery pq){Set<Long> scoped=AdminDepotAccess.depotIds();Page<DriverLeave> page=leaves.findAll((root,cq,cb)->{List<Predicate> p=new ArrayList<>();if(!scoped.isEmpty())p.add(root.get("driver").get("primaryDepot").get("depotId").in(scoped));if(driverId!=null)p.add(cb.equal(root.get("driver").get("driverId"),driverId));if(status!=null)p.add(cb.equal(root.get("status"),status));return cb.and(p.toArray(Predicate[]::new));},pageable(pq,Set.of("fromDate","toDate","status"),"fromDate"));return result(page);}
    public boolean leaveConflict(Long driverId,LocalDate from,LocalDate to){return leaves.hasConflict(driverId,from,to);}
    public Optional<DriverLeave> findLeave(Long id){return leaves.findById(id);}
    public DriverLeave saveLeave(DriverLeave leave){return leaves.save(leave);}
    private Pageable pageable(PageQuery q,Set<String> allowed,String fallback){String sort=allowed.contains(q.sortBy())?q.sortBy():fallback;return PageRequest.of(q.page(),q.size(),Sort.by(q.ascending()?Sort.Direction.ASC:Sort.Direction.DESC,sort));}
    private <T> PageResult<T> result(Page<T> p){return new PageResult<>(p.getContent(),p.getNumber(),p.getSize(),p.getTotalElements(),p.getTotalPages());}
}
