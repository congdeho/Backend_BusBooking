package com.example.busbookingmanagement.presentation.rest.admin;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.dto.response.PageResponse;
import com.example.busbookingmanagement.application.service.AdminDriverService;
import com.example.busbookingmanagement.domain.model.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.Map;

@RestController @RequestMapping("/api/admin/v1/drivers") @RequiredArgsConstructor
public class AdminDriverController {
    private final AdminDriverService service;
    @GetMapping @PreAuthorize("hasAuthority('driver.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public PageResponse<AdminDriverResponse> search(@RequestParam(required=false)String q,@RequestParam(required=false)Driver.Status status,@RequestParam(required=false)Long depotId,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size,@RequestParam(defaultValue="driverId,desc")String sort){return PageResponse.from(service.search(q,status,depotId,pageQuery(page,size,sort)));}
    @GetMapping("/{id}") @PreAuthorize("hasAuthority('driver.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public AdminDriverResponse get(@PathVariable Long id){return service.get(id);}
    @PostMapping @PreAuthorize("hasAuthority('driver.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public AdminDriverResponse create(@Valid @RequestBody AdminDriverRequest r){return service.create(r);}
    @PutMapping("/{id}") @PreAuthorize("hasAuthority('driver.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public AdminDriverResponse update(@PathVariable Long id,@Valid @RequestBody AdminDriverRequest r){return service.update(id,r);}
    @GetMapping("/shifts") @PreAuthorize("hasAuthority('driver.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public PageResponse<DriverShiftResponse> shifts(@RequestParam(required=false)Long driverId,@RequestParam(required=false)Long depotId,@RequestParam(required=false)Instant from,@RequestParam(required=false)Instant to,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size,@RequestParam(defaultValue="startsAt,asc")String sort){return PageResponse.from(service.shifts(driverId,depotId,from,to,pageQuery(page,size,sort)));}
    @PostMapping("/shifts") @PreAuthorize("hasAuthority('driver.schedule.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public DriverShiftResponse createShift(@Valid @RequestBody DriverShiftRequest r){return service.createShift(r);}
    @PostMapping("/shifts/{id}/status") @PreAuthorize("hasAuthority('driver.schedule.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public DriverShiftResponse shiftStatus(@PathVariable Long id,@RequestBody Map<String,String> body){return service.transitionShift(id,DriverShift.Status.valueOf(body.get("status")),body.get("reason"));}
    @GetMapping("/leaves") @PreAuthorize("hasAuthority('driver.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public PageResponse<DriverLeaveResponse> leaves(@RequestParam(required=false)Long driverId,@RequestParam(required=false)DriverLeave.Status status,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size,@RequestParam(defaultValue="fromDate,desc")String sort){return PageResponse.from(service.leaves(driverId,status,pageQuery(page,size,sort)));}
    @PostMapping("/leaves") @PreAuthorize("hasAuthority('driver.schedule.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public DriverLeaveResponse createLeave(@Valid @RequestBody DriverLeaveRequest r){return service.createLeave(r);}
    @PostMapping("/leaves/{id}/status") @PreAuthorize("hasAuthority('driver.schedule.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public DriverLeaveResponse leaveStatus(@PathVariable Long id,@RequestBody Map<String,String> body){return service.transitionLeave(id,DriverLeave.Status.valueOf(body.get("status")),body.get("reason"));}
    private PageQuery pageQuery(int page,int size,String sort){String[]p=sort.split(",",2);return new PageQuery(page,size,p[0],p.length<2||!"desc".equalsIgnoreCase(p[1]));}
}
