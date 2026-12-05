package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.domain.model.*;
import java.time.*;
import java.util.Optional;

public interface AdminDriverStore {
    PageResult<Driver> searchDrivers(String query, Driver.Status status, Long depotId, PageQuery pageQuery);
    Optional<Driver> findDriver(Long id);
    boolean licenseExists(String licenseNumber, Long excludingId);
    Driver saveDriver(Driver driver);
    PageResult<DriverShift> searchShifts(Long driverId, Long depotId, Instant from, Instant to, PageQuery pageQuery);
    boolean shiftConflict(Long driverId, Instant startsAt, Instant endsAt);
    Optional<DriverShift> findShift(Long id);
    DriverShift saveShift(DriverShift shift);
    PageResult<DriverLeave> searchLeaves(Long driverId, DriverLeave.Status status, PageQuery pageQuery);
    boolean leaveConflict(Long driverId, LocalDate fromDate, LocalDate toDate);
    Optional<DriverLeave> findLeave(Long id);
    DriverLeave saveLeave(DriverLeave leave);
}
