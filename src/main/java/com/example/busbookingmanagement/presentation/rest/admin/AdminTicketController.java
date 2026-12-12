package com.example.busbookingmanagement.presentation.rest.admin;
import io.swagger.v3.oas.annotations.Operation;
import com.example.busbookingmanagement.application.common.PageQuery;import com.example.busbookingmanagement.application.dto.admin.*;import com.example.busbookingmanagement.application.dto.response.PageResponse;import com.example.busbookingmanagement.application.service.*;import com.example.busbookingmanagement.domain.model.Ticket;import jakarta.validation.Valid;import lombok.RequiredArgsConstructor;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.web.bind.annotation.*;import java.util.Map;
@RestController @RequestMapping("/api/admin/v1/tickets") @RequiredArgsConstructor
public class AdminTicketController{
 private final TicketLifecycleService service;
 @GetMapping @PreAuthorize("hasAuthority('ticket.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")public PageResponse<AdminTicketResponse> search(@RequestParam(required=false)String q,@RequestParam(required=false)Ticket.Status status,@RequestParam(required=false)Long tripId,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size,@RequestParam(defaultValue="ticketId,desc")String sort){String[]x=sort.split(",",2);return PageResponse.from(service.search(q,status,tripId,new PageQuery(page,size,x[0],x.length<2||!"desc".equalsIgnoreCase(x[1]))));}
 @PostMapping("/booking/{bookingId}/issue") @PreAuthorize("hasAuthority('ticket.issue') or hasAnyRole('ADMIN','SUPER_ADMIN')")public java.util.List<AdminTicketResponse> issue(@PathVariable Long bookingId){return service.issueResponses(bookingId);}
 @Operation(summary = "Đổi mã QR cho vé chưa lên xe")
 @PostMapping("/{id}/reissue") @PreAuthorize("hasAuthority('ticket.issue') or hasAnyRole('ADMIN','SUPER_ADMIN')")public AdminTicketResponse reissue(@PathVariable Long id){return service.reissue(id);}
 @GetMapping("/{id}/qr") @PreAuthorize("hasAuthority('ticket.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")public Map<String,String> qr(@PathVariable Long id){return service.qrDetails(id);}
 @Operation(summary = "Xác nhận khách lên xe", description = "Vé đã lên xe trả alreadyBoarded và thời gian xác nhận đầu tiên nếu có")
 @PostMapping("/scan") @PreAuthorize("hasAuthority('ticket.scan') or hasAnyRole('ADMIN','SUPER_ADMIN')")public TicketScanResponse scan(@RequestHeader("Idempotency-Key")String key,@Valid@RequestBody TicketScanRequest r){return service.scan(key,r);}
 @Operation(summary = "Liệt kê chuyến có thể xác nhận lên xe")
 @GetMapping("/boarding-trips")
 @PreAuthorize("hasAuthority('ticket.scan') or hasAnyRole('ADMIN','SUPER_ADMIN')")
 public java.util.List<TicketTripInfo> boardingTrips() {
     return service.boardingTrips();
 }

 @Operation(summary = "Hoàn tất toàn bộ vé đã lên xe của chuyến đã đến nơi")
 @PostMapping("/trips/{tripId}/complete")
 @PreAuthorize("hasAuthority('ticket.scan') or hasAnyRole('ADMIN','SUPER_ADMIN')")
 public TripTicketCompletionResponse completeTripTickets(@PathVariable Long tripId) {
     return service.completeTripTickets(tripId);
 }
}
