# Tài liệu API tổng hợp — Backend BusBooking (Tiếng Việt)

Phiên bản tài liệu: 1.2
Base URL (local dev): `http://localhost:8080`

Tổng quan
- Tài liệu này là bản tổng hợp các endpoint hiện có của backend BusBooking. Bao gồm mô tả endpoint, phương thức, auth/role yêu cầu, tham số chính, mẫu request/response và các chú ý vận hành (CORS, JWT, VNPAY, WebSocket).
- Header mặc định: `Content-Type: application/json` và `Accept: application/json`.
- Endpoint yêu cầu xác thực phải đính kèm header: `Authorization: Bearer <JWT>`.
- Định dạng thời gian: ISO-8601 (ví dụ `2025-11-19T08:00:00`).

Định dạng lỗi chuẩn RFC 7807 (ví dụ):
```
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Dữ liệu không hợp lệ",
  "instance": "/api/...",
  "code": "VALIDATION_FAILED",
  "traceId": "..."
}
```

Chú ý ngữ nghĩa role/authority
- DB lưu role như: `ADMIN`, `STAFF`, `CUSTOMER`.
- Trong Spring Security, `hasRole("ADMIN")` kiểm tra authority `ROLE_ADMIN`.
- Hệ thống hiện cấp cả `ROLE_{NAME}` và `{NAME}` vào principal lúc xác thực để tránh mismatch (cả `ROLE_ADMIN` và `ADMIN`).

=== 1) AUTH ===

1.1 POST /api/auth/login
- Mô tả: Đăng nhập bằng email/password.
- Auth: Không
- Request:
```
{ "email": "admin@example.com", "password": "123456" }
```
- Response 200:
```
{
  "token": "<JWT>",
  "user": { "userId":1, "fullName":"Nguyễn Văn A", "email":"admin@example.com", "role":"ADMIN" }
}
```
- Lỗi: 400 (thiếu param), 401 (invalid credentials), 403 (account inactive)

1.2 POST /api/auth/register
- Mô tả: Đăng ký user mới (public register)
- Auth: Không
- Request mẫu:
```
{ "fullName":"X", "email":"x@example.com", "password":"123456", "phone":"090..." }
```
- Response 200: `AuthResponse` giống login

1.3 POST /api/auth/google
- Mô tả: Đăng nhập/đăng ký qua Google ID token
- Auth: Không
- Request:
```
{ "idToken": "<google-id-token>" }
```
- Flow (tóm tắt):
  1. Backend gọi `https://oauth2.googleapis.com/tokeninfo?id_token=<idToken>` để verify.
  2. Kiểm tra `aud` === `GOOGLE_CLIENT_ID` cấu hình trên server và `email_verified` là true.
  3. Nếu user không tồn tại -> tạo user mới (role mặc định `CUSTOMER`, tạo password ngẫu nhiên/hashed).
  4. Sinh JWT và trả về `token` + `user` info.

1.4 GET /api/auth/profile
- Mô tả: Lấy profile user đang đăng nhập
- Auth: Có
- Response 200 mẫu:
```
{ "userId":1, "fullName":"...", "email":"...", "phone":"...", "role":"ADMIN" }
```

1.5 POST /api/auth/refresh
- Mô tả: Tạo token mới (nếu sử dụng refresh tokens)
- Auth: Có
- Response 200: `{ "token": "<newToken>" }`


=== 2) USERS ===

2.1 GET /api/users/me
- Mô tả: Lấy profile hiện tại
- Auth: Có

2.2 PUT /api/users/me
- Mô tả: Cập nhật profile
- Auth: Có
- Request mẫu:
```
{ "fullName":"Tên mới", "phone":"090...", "password":"newpass" }
```
- Lưu ý: Nếu thay password, backend phải hash (BCrypt).

2.3 GET /api/users
- Mô tả: Lấy danh sách users
- Auth: ADMIN
- Query params: page, size, role, status, q (search)

2.4 POST /api/users
- Mô tả: Tạo user (Admin create)
- Auth: ADMIN


=== 3) ROLES ===

GET /api/roles
- Mô tả: Danh sách roles
- Auth: Không


=== 4) BUSES ===

4.1 GET /api/buses
- Mô tả: Lấy danh sách bus (có thể filter)
- Query: page,size,busType,driverId,status
- Auth: Không (public read)

4.2 GET /api/buses/{id}
- Mô tả: Chi tiết bus
- Auth: Không

4.3 POST /api/buses
4.4 PUT /api/buses/{id}
4.5 DELETE /api/buses/{id}
- Mô tả: CRUD buses
- Auth: ADMIN


=== 5) DRIVERS ===
- Endpoint CRUD tương tự BUSES (ADMIN)


=== 6) ROUTES ===

GET /api/routes
GET /api/routes/{id}
POST/PUT/DELETE (ADMIN)
- Route object sample:
```
{ "routeId":1, "startPoint":"TP.HCM", "endPoint":"Đà Lạt", "distanceKm":320.00, "basePrice":300000.00 }
```


=== 7) SCHEDULES ===

7.1 GET /api/schedules
- Query: routeId,date,busId,status,page,size
- Auth: public read

7.2 GET /api/schedules/{id}
7.3 POST/PUT/DELETE /api/schedules (ADMIN)
- POST sample:
```
{ "routeId":1, "busId":1, "departureTime":"2025-12-01T08:00:00Z", "arrivalTime":"2025-12-01T14:00:00Z", "availableSeats":40 }
```


=== 8) SEATS ===

8.1 GET /api/seats/schedule/{scheduleId}
- Mô tả: Lấy map ghế cho chuyến. Trả tất cả trạng thái (AVAILABLE, BOOKED, MAINTENANCE) — frontend có thể hiển thị map đầy đủ.
- Auth: Không

8.2 GET /api/seats/bus/{busId}


=== 9) BOOKINGS ===

9.1 POST /api/bookings
- Auth: khách đã đăng nhập cho chính tài khoản mình, hoặc quản trị viên.
- Tạo booking `PENDING`. Khi có `seatIds`, giữ toàn bộ ghế trên MySQL trong cùng transaction; backend tính giá từ tuyến và loại xe. Ghế không hợp lệ hoặc đã được chọn làm rollback booking.
- Request example:
```
{
  "userId": 12,
  "scheduleId": 27,
  "seatIds": [101, 102]
}
```
- Response HTTP 200 gồm `bookingId`, `bookingCode`, `status` và `finalAmount`. Không dùng các trường giá khách gửi để thanh toán.
- Client cũ có thể gửi `POST /api/bookings/{id}/seats` với `seatIds` cho booking chờ thanh toán thuộc quyền của mình.

9.2 GET /api/bookings — chỉ quản trị viên.
9.3 GET /api/bookings/{id}, GET /api/bookings/{id}/details, GET /api/bookings/user/{userId} — chủ booking/tài khoản hoặc quản trị viên.
9.4 DELETE /api/bookings/{id} — tương thích với bước dọn đơn checkout của chủ đơn hoặc quản trị viên. Chỉ nhả ghế và chuyển sang `EXPIRED` đối với đơn `PENDING` chưa thu tiền và chưa có giao dịch VNPay đang chờ xác nhận. Gọi lại trên đơn `EXPIRED` trả `204`. Các trường hợp còn lại trả `409`.

9.5 POST /api/bookings/{id}/cancellation-request

- Chủ đơn gửi `{ "reason": "..." }` có nội dung tối đa 255 ký tự. Đơn phải đã xác nhận, có một giao dịch VNPay thành công, chưa có khách lên xe hoặc vé đã sử dụng và còn ít nhất 24 giờ trước giờ khởi hành. Giao dịch còn chờ xác nhận, đang hoàn tiền hoặc đã hoàn đủ thì trả `409`.
- Trả `200` cùng `id`, `status`, `amount`, `requestedAt` và `rejectionNote` khi bị từ chối. Gửi lại cùng đơn đang xử lý hoặc đã hoàn trả về yêu cầu hiện có.
- `GET /api/bookings/{id}/details` trả `bookingCode`, `meta.canRequestCancellation` và `cancellationRequest`. Mã QR tạm dừng sau khi yêu cầu được duyệt.
- Chi tiết đơn trả trạng thái chuyến ở `schedule.status` và trạng thái từng vé, `ticketCode`, `boardedAt` nếu có lần xác nhận lên xe. Chỉ trả ảnh QR của vé chờ lên xe thuộc đơn đã xác nhận và chuyến còn hiệu lực.


=== 10) PAYMENTS ===

10.1 POST /api/payments/checkout
- Auth: authenticated booking owner hoặc nhân viên được cấp quyền.
- Tạo/reuse Payment `PENDING`, sinh `vnp_TxnRef` duy nhất và trả URL VNPay đã ký.
- Request: `{ "bookingId":1, "locale":"vn", "bankCode":"NCB" }` (`bankCode` không bắt buộc).
- Response gồm `paymentId`, `bookingId`, `merchantReference`, `paymentUrl`, `expiresAt`.
- Số tiền luôn lấy từ booking phía server; client không được truyền giá thanh toán.
- Trả HTTP 503 nếu backend chưa có mã merchant và khóa ký VNPay.

10.2 GET /api/payments/vnpay/ipn
- Auth: public; bảo vệ bằng HMAC-SHA512 và đối chiếu `vnp_TmnCode`, `vnp_TxnRef`, số tiền, trạng thái hiện tại.
- Đây là endpoint server-to-server chính thức để xác nhận thanh toán.
- Response theo contract VNPay: `{ "RspCode":"00", "Message":"Confirm Success" }`.
- Xử lý idempotent: callback lặp trả `02` và không phát hành trùng vé/hóa đơn/thông báo.
- Callback thất bại xác định sẽ giải phóng ghế của booking chờ thanh toán. Trường hợp cần đối soát trả `99`.

10.3 POST /api/payments/vnpay/confirm
- Auth: public; endpoint tương thích với client hiện tại sau khi trình duyệt quay về Return URL.
- Nhận query VNPay dưới dạng `application/x-www-form-urlencoded`. Backend kiểm tra chữ ký, mã merchant, mã giao dịch và số tiền.
- Response giữ `success`, `paymentId`, `bookingId`, `invoiceId`, `message` và bổ sung `status` (`PENDING`, `SUCCESS`, `FAILED` hoặc `null` nếu không xác minh được).
- Mặc định trả trạng thái đã lưu bởi IPN. Profile `mysql-demo` cho phép Return đã xác minh xử lý cùng giao dịch theo cơ chế idempotent của IPN.

10.4 GET /api/payments/status/{bookingId}
- Auth: booking owner hoặc nhân viên được cấp quyền.
- Trả DTO của giao dịch mới nhất, không trả JPA entity.


=== 11) PROMOTIONS ===
- GET /api/promotions
- GET /api/promotions/{code}
- Admin CRUD endpoints (ADMIN)


=== 12) INVOICES ===
- GET /api/invoices/{id} (owner/admin) -> trả invoice JSON hoặc link PDF


=== 13) NOTIFICATIONS ===
- GET /api/notifications (user)
- POST /api/notifications (system/admin)
- Notification types: EMAIL, PUSH, etc.


=== 14) TICKETS ===
- GET /api/tickets/booking/{bookingId} (owner) -> list tickets + qrCode


=== 15) ADMIN ENDPOINTS ===
- GET /api/admin/overview (ADMIN) — thống kê tổng quát: tổng users/bookings/payments/tickets/buses, recent bookings/payments/users, revenue series, top schedules
- GET /api/admin/bookings (ADMIN)
- CRUD endpoints cho quản trị: buses/drivers/routes/schedules/users/promotions
- Security: `/api/admin/v1/**` yêu cầu tài khoản nhân viên đang hoạt động hoặc vai trò nhân viên tích hợp. Hồ sơ nhân viên đang hoạt động có thể dùng vai trò tự tạo. Các endpoint kiểm tra quyền nghiệp vụ theo từng thao tác.
- API quản lý tài khoản, vai trò và CRUD quản trị cũ yêu cầu `ADMIN` hoặc `SUPER_ADMIN`. Khách dùng `/api/auth/profile` để quản lý hồ sơ của mình.
- Phạm vi bãi được nạp từ cơ sở dữ liệu mỗi lần xác thực: các truy vấn chuyến, đơn, vé, tồn kho, bãi, đội xe, tài xế và bảo trì lọc theo bãi trước khi phân trang. Các thao tác theo ID kiểm tra bãi của tài nguyên. Mục tổng hợp toàn hệ thống như Dashboard, Tài chính, Báo cáo, Nhật ký, Cấu hình và RBAC cần phạm vi toàn hệ thống. Các báo cáo lịch sử giao dịch trong CRM lọc theo bãi của chuyến. Admin toàn hệ thống tiếp tục truy cập xuyên bãi.

15.1 Customer CRM — `/api/admin/v1/customers`

- Tất cả endpoint yêu cầu JWT nhân viên và được chặn tiếp bằng method security.
- `GET /api/admin/v1/customers`: permission `customer.read`; query `page`, `size`, `sort`, `q`, `status`; trả `PageResponse<AdminCustomerSummaryResponse>`.
- `GET /api/admin/v1/customers/{id}`: permission `customer.read`; trả hồ sơ cùng tối đa 50 booking, vé và thanh toán gần nhất, ghi chú, tag và consent. Email/điện thoại/địa chỉ/ngày sinh bị mask nếu thiếu `customer.pii.read`. Mỗi lần xem PII đầy đủ được ghi audit `customer.pii.view`.
- `PUT /api/admin/v1/customers/{id}`: permission `customer.manage`; cập nhật họ tên, điện thoại, ngày sinh, giới tính và địa chỉ bằng `CustomerProfileUpdateRequest`.
- `POST /api/admin/v1/customers/{id}/blacklist`: permission `customer.manage`; body `{ "blacklisted": true, "reason": "...", "until": "2027-01-31" }`. Khi thêm blacklist, lý do là bắt buộc.
- `POST /api/admin/v1/customers/{id}/status`: permission `customer.manage`; body `{ "status": "INACTIVE", "reason": "..." }`; khóa/mở tài khoản, không xóa khách hàng.
- `POST /api/admin/v1/customers/{id}/notes`: permission `customer.manage`; body `{ "content": "..." }`; ghi chú nội bộ là bất biến.
- `POST /api/admin/v1/customers/{id}/tags`: permission `customer.manage`; body `{ "code": "VIP", "name": "Khách VIP", "color": "#1677ff" }`; tự tạo tag nếu chưa có và gán idempotent.
- `PUT /api/admin/v1/customers/{id}/consents`: permission `customer.manage`; body `{ "type": "MARKETING_EMAIL", "granted": false, "source": "CALL_CENTER", "policyVersion": "v1" }`.
- Không endpoint CRM nào hard-delete khách hàng hoặc lịch sử giao dịch. Các mutation và lần đọc PII đều ghi `audit_logs`.

15.2 Trip status — `/api/admin/v1/trips/{id}/status`

- `POST /api/admin/v1/trips/{id}/status`: body `{ "status": "BOARDING", "reason": "..." }`; yêu cầu `trip.cancel` nếu chuyển sang `CANCELLED`, `trip.update` cho các chuyển trạng thái khác, hoặc vai trò `ADMIN`/`SUPER_ADMIN`.
- Luồng bình thường: `DRAFT → OPEN_FOR_SALE → BOARDING → DEPARTED → ARRIVED`.
- Cho phép hoàn tác `BOARDING → OPEN_FOR_SALE` khi chưa có vé ở trạng thái `BOARDED` hoặc `USED`; hoàn tác bắt buộc có `reason` và được ghi audit cùng trạng thái trước/sau.
- `GET /api/admin/v1/trips/{id}/cancellation-impact`: cùng quyền hủy chuyến, trả `tripId`, `activeBookings`, `unsettledPayments`, `boardedPassengers`, `cancellableStatus`.
- Hủy chuyến cần `reason` tối đa 255 ký tự. Còn đơn chờ thanh toán/đã xác nhận, giao dịch cần đối soát hoặc hoàn tiền, hay đã có hành khách lên xe thì trả 409. Xử lý từng đơn trước, sau đó hủy chuyến để nhả các lượt giữ ghế còn lại.
- `POST /api/admin/v1/bookings/{id}/cancel`: quyền `booking.manage` hoặc quản trị, body `{ "reason": "..." }` tối đa 255 ký tự. Đơn đang có xác nhận VNPay chờ, vé đã lên xe/đã sử dụng hoặc chuyến đã khởi hành bị chặn. Đơn đã thu tiền cần hoàn đủ và ghi nhận hoàn tiền trước khi hủy. Hủy và vô hiệu QR, trả ghế, ghi lịch sử diễn ra cùng giao dịch. Email thông báo được gửi sau commit theo cấu hình SMTP.
- `GET /api/admin/v1/finance/refunds` hiển thị yêu cầu từ khách cùng các hồ sơ hoàn tiền, trường `bookingCancellation` phân biệt yêu cầu hủy vé. `POST /api/admin/v1/finance/refunds/{id}/status` duyệt hoặc từ chối với quyền `finance.refund`, `ticket.refund` hoặc quản trị viên có phạm vi toàn hệ thống. Yêu cầu đã duyệt tạm khóa quét và cấp lại QR. Sau khi hoàn tiền ngoài hệ thống, ghi nhận `COMPLETED` để đồng thời hủy đơn, vô hiệu hóa vé và trả ghế. Quy trình hoàn tiền do nhân viên tự tạo giữ cách xử lý hiện tại.
- `POST /api/admin/v1/fleet/buses` tạo sơ đồ ghế vật lý theo `totalSeats` và trả thêm `seatNumbers`. `PUT` bổ sung sơ đồ cho xe cũ chưa có ghế. Khi đã có sơ đồ, việc sửa hồ sơ giữ nguyên ghế và sức chứa.
- `GET /api/admin/v1/trips/{id}/seat-inventory` trả bản xem trước của xe hiện tại khi chuyến là `DRAFT` và chưa tạo tồn kho. Mở bán kiểm tra ghế thuộc xe và có ghế khả dụng. Giữ ghế chỉ hỗ trợ chuyến mở bán hoặc đang đón khách.

15.3 Staff RBAC — `/api/admin/v1/rbac`

- `GET /api/admin/v1/rbac/staff`: permission `rbac.read`; query `page`, `size`, `sort`, `q`, `status`; trả danh sách nhân viên có phân trang cùng toàn bộ role hiện được gán. Tài khoản chỉ có role `CUSTOMER` không xuất hiện trong danh sách này.
- `POST /api/admin/v1/rbac/staff`: vai trò `ADMIN` hoặc `SUPER_ADMIN`; tạo đồng thời tài khoản, hồ sơ nhân viên, vai trò và phạm vi bãi. Body gồm `fullName`, `email`, `phone`, `password` tạm thời, `employeeCode`, `jobTitle`, `primaryDepotId`, `depotIds`, `roleIds`; trả `201`. Email và mã nhân viên phải duy nhất, mật khẩu được băm trước khi lưu, không cho gán role `CUSTOMER`, và chỉ bãi `ACTIVE` mới được dùng.
- `GET /api/admin/v1/rbac/roles`: permission `rbac.read`; trả danh sách vai trò và permission code.
- `GET /api/admin/v1/rbac/permissions`: permission `rbac.read`; trả danh mục permission đang hoạt động.
- `POST /api/admin/v1/rbac/roles`: vai trò `ADMIN` hoặc `SUPER_ADMIN`; tạo vai trò mới với body `{ "roleName": "SALES_SUPERVISOR", "description": "Giám sát bán vé", "permissionCodes": ["booking.read"] }`, trả `201`. `roleName` phải duy nhất và chỉ gồm chữ in hoa, số, dấu gạch dưới.
- `PUT /api/admin/v1/rbac/users/{userId}/roles`: vai trò `ADMIN` hoặc `SUPER_ADMIN`; body `{ "roleIds": [1, 2] }`; danh sách không được rỗng và thay thế toàn bộ vai trò hiện tại của nhân viên.
- `PUT /api/admin/v1/rbac/roles/{roleId}/permissions`: vai trò `ADMIN` hoặc `SUPER_ADMIN`; body `{ "permissionCodes": ["trip.read", "trip.update"] }`; thay thế permission của vai trò và ghi audit.
- Đổi vai trò và quyền cần `ADMIN` hoặc `SUPER_ADMIN`. Chỉ `SUPER_ADMIN` được gán vai trò quản trị tối cao. Tiền tố `ROLE_` được dành riêng. Mọi lần tạo vai trò hoặc thay đổi quyền đều được ghi audit.
- Migration V16 áp ma trận quyền riêng cho vai trò tích hợp. Thu ngân, điều độ và hỗ trợ không được cấp quyền quản lý phân quyền hoặc hoàn tiền trong ma trận mặc định. Vai trò tự tạo và quan hệ gán vai trò được giữ lại.

15.4 Audit log — `/api/admin/v1/audit-logs`

- `GET /api/admin/v1/audit-logs`: permission `audit.read`; hỗ trợ `action`, `resourceType`, `actorUserId`, `from`, `to`, `page`, `size`; thời gian dùng ISO-8601 UTC và kết quả mới nhất đứng trước.
- Audit log là chỉ đọc qua HTTP; endpoint không cung cấp thao tác sửa hoặc xóa.

15.5 Promotions — `/api/admin/v1/promotions`

- `GET /api/admin/v1/promotions`: permission `promotion.read`; hỗ trợ `q`, `status`, `page`, `size`.
- `POST /api/admin/v1/promotions`: permission `promotion.manage`; tạo mã giảm theo phần trăm hoặc số tiền, mức đơn tối thiểu, quota tổng/quota khách và thời gian hiệu lực.
- `PUT /api/admin/v1/promotions/{id}`: permission `promotion.manage`; promotion đã phát sinh booking không được đổi loại hoặc giá trị giảm để bảo toàn lịch sử giá.
- `POST /api/admin/v1/promotions/{id}/archive`: permission `promotion.manage`; archive thay cho hard-delete.

15.6 Finance and refunds — `/api/admin/v1/finance`

- `GET /api/admin/v1/finance/summary`: permission `finance.read`; trả doanh thu thành công, tổng đã hoàn, doanh thu ròng và số yêu cầu chờ duyệt.
- `GET /api/admin/v1/finance/payments`: permission `finance.read`; lọc theo từ khóa, trạng thái và phương thức.
- `GET /api/admin/v1/finance/refunds`: permission `finance.read`; lọc danh sách hoàn tiền theo trạng thái.
- `POST /api/admin/v1/finance/refunds`: permission `finance.refund` hoặc `ticket.refund`; tạo yêu cầu hoàn tiền. Payment được pessimistic-lock và tổng tiền đang yêu cầu/đã duyệt/đã hoàn không được vượt số tiền thanh toán thành công.
- `POST /api/admin/v1/finance/refunds/{id}/status`: permission hoàn tiền; state machine `REQUESTED → APPROVED|REJECTED`, `APPROVED → COMPLETED`. Phiên bản đầu ghi nhận hoàn tiền gateway/thủ công, không giả lập callback VNPay.

15.7 Customer support — `/api/admin/v1/support-cases`

- `GET /api/admin/v1/support-cases` và `GET /{id}`: permission `support.read`; tìm kiếm, lọc trạng thái/ưu tiên/người phụ trách và xem comment.
- `POST /api/admin/v1/support-cases`: permission `support.manage`; tạo case cho khách hàng và có thể phân công ngay.
- `POST /api/admin/v1/support-cases/{id}/status`: permission `support.manage`; cập nhật trạng thái hoặc người phụ trách.
- `POST /api/admin/v1/support-cases/{id}/comments`: permission `support.manage`; thêm phản hồi hoặc ghi chú nội bộ bất biến.

15.8 Reports and settings

- `GET /api/admin/v1/reports/summary`: permission `report.read` hoặc `report.export`; trả aggregate doanh thu, booking, vé, chuyến và breakdown, không tải toàn bộ bảng vào memory.
- `GET /api/admin/v1/settings`: permission `settings.read`; tìm/lọc cấu hình. Giá trị sensitive luôn trả `********`.
- `PUT /api/admin/v1/settings/{id}`: permission `settings.manage`; cập nhật giá trị bằng optimistic locking và ghi audit, không trả secret thô.

15.9 Dashboard operations — `/api/admin/v1/dashboard`

- Quyền truy cập: `dashboard.read` hoặc vai trò `ADMIN`/`SUPER_ADMIN`, đồng thời có phạm vi toàn hệ thống.
- `GET /summary`, `GET /revenue`, `GET /occupancy` và `GET /trip-performance` nhận tùy chọn `fromDate=YYYY-MM-DD&toDate=YYYY-MM-DD`. Khoảng ngày bao gồm cả hai mốc theo giờ Việt Nam và tối đa 90 ngày. Trả `400` nếu thiếu một mốc, sai định dạng, đảo thứ tự hoặc vượt giới hạn.
- `GET /summary`: lọc doanh thu theo ngày thanh toán, đơn theo ngày đặt, vé theo ngày phát hành và chuyến hoạt động theo ngày khởi hành. Xe và tài xế là số đang hoạt động hiện tại. Bỏ bộ lọc để lấy số liệu tổng.
- `GET /revenue`: chuỗi doanh thu thành công và số giao dịch theo ngày, điền 0 cho ngày không phát sinh. Khi không truyền khoảng ngày, giữ tham số `days` với mặc định 14 và giới hạn 1–90 ngày gần nhất.
- `GET /occupancy`: tổng ghế tồn kho, số ghế đã bán/đang giữ/bị chặn và tỷ lệ lấp đầy của các chuyến theo ngày khởi hành. Bỏ bộ lọc để lấy số liệu tổng.
- `GET /trip-performance`: mã tuyến `routeId`, số chuyến có tồn kho ghế, số ghế và tỷ lệ lấp đầy theo tuyến, lọc bằng ngày khởi hành. Trả tất cả tuyến khớp khoảng ngày để sắp xếp toàn bộ ở giao diện. Giữ giới hạn 10 tuyến cho truy vấn không có khoảng ngày.
- `GET /alerts`: cảnh báo giấy tờ xe, GPLX và chuyến thiếu tài nguyên; chỉ trả dữ liệu vận hành, không lộ thông tin nhạy cảm.


15.10 Quét vé lên xe và hoàn tất vé theo chuyến — `/api/admin/v1/tickets`

- Cả hai thao tác yêu cầu JWT nhân viên có quyền `ticket.scan` hoặc vai trò `ADMIN`/`SUPER_ADMIN`.
- `GET /api/admin/v1/tickets/boarding-trips`: trả mã chuyến, tuyến, biển số, giờ khởi hành và cửa đón của các chuyến đang đón khách hoặc đã khởi hành.
- `GET /api/admin/v1/tickets`: quyền `ticket.read` hoặc vai trò quản trị. Mỗi vé có thông tin `trip` và cờ `canRotateQr`.
- `POST /api/admin/v1/tickets/scan`: header `Idempotency-Key`, body `{ "qrPayload": "...", "action": "BOARD", "tripId": 12 }`. `BOARD` yêu cầu mã chuyến đã chọn. Vé của chuyến khác trả 409; vé hợp lệ chuyển sang `BOARDED` khi đơn đã xác nhận và chuyến đang đón khách hoặc đã khởi hành. Kết quả kèm thông tin `trip`. Hai thao tác tương thích `CHECK_IN` và `USE` không bắt buộc gửi `tripId`.
- Quét lại vé `BOARDED` bằng khóa mới trả `alreadyBoarded: true` và `scannedAt` của lần xác nhận đầu nếu có. Gửi lại cùng khóa, vé, thao tác và chuyến trả `replayed: true`. Hai trường hợp đều giữ nguyên dữ liệu lên xe. Vé đã hoàn tất chuyến trả `409` khi thực hiện `BOARD` mới.
- `POST /api/admin/v1/tickets/{id}/reissue`: quyền `ticket.issue` hoặc vai trò quản trị. Đổi mã QR và vô hiệu mã cũ cho vé chưa lên xe, đơn đã xác nhận, chuyến chưa kết thúc đón khách. Giữ nguyên đặt vé và trạng thái vé.
- `POST /api/admin/v1/tickets/trips/{tripId}/complete`: không cần body. Khi chuyến ở trạng thái `ARRIVED` hoặc `COMPLETED`, chuyển các vé `BOARDED` của chuyến đó sang `USED`, ghi lịch sử cho từng vé và trả `{ "tripId": 12, "completedTickets": 8 }`. Gọi lại trả số vé mới hoàn tất bằng 0 nếu không còn vé `BOARDED`. Chuyến chưa đến nơi trả 409, chuyến không tồn tại trả 404.

=== 16) SWAGGER / OPENAPI ===
- OpenAPI JSON: `GET /v3/api-docs`
- Swagger UI: `GET /swagger-ui/index.html` hoặc `/swagger-ui.html`
- Cần permitAll cho `/v3/api-docs/**` và `/swagger-ui/**` trong `SecurityConfig` để UI load được khi auth bật.


=== 17) WEBSOCKET / GIỮ GHẾ ===
- Kết nối SockJS/STOMP tại `/ws/seats`. Handshake công khai theo danh sách origin được phép.
- Đăng ký `/topic/seats/{scheduleId}` để nhận sơ đồ ghế theo chuyến. Gửi `{ "scheduleId": 27 }` đến `/app/seat-snapshot` sau khi đăng ký. Đích cũ `/app/booked-seats` cũng chỉ trả snapshot.
- Gửi `{ "scheduleId": 27, "seatId": 101, "holderId": "tab-id" }` đến `/app/hold-seat` hoặc `/app/release-seat`. Quyền nhả ghế gắn với phiên STOMP; `holderId` dùng để đối chiếu phản hồi.
- Kết quả giữ trả riêng ở `/user/queue/seat-holds`, chứa `heldSeatId` hoặc `failedSeatIds`. Snapshot chung chứa `scheduleId` và `seats`. Ghế đã đặt/khóa trong MySQL được ưu tiên.
- Giữ WebSocket nằm trong bộ nhớ tối đa 5 phút và được giải phóng khi mất kết nối. Checkout khóa ghế theo chuyến trong MySQL.


=== 18) CORS & DEPLOY NOTES ===
- Backend CORS config uses explicit allowed origins (do not use `*` when `allowCredentials=true`). Include dev origins:
  - `http://localhost:3000` (React) and `http://localhost:5173` (Vite) etc.
- Ensure `Access-Control-Expose-Headers` includes `Authorization` if you expect backend to set tokens in response header.
- In `SecurityConfig`, CORS bean is picked up via `cors(c -> c.configurationSource(corsConfigurationSource))`.
- If frontend sees Authorization missing in network calls, check browser preflight and server's `Access-Control-Allow-Headers`/`Expose-Headers`.


=== 19) JWT / AUTHENTICATION NOTES ===
- JWT created by backend includes claims: subject = userId (string), `email`, `name`, `role`.
- `JwtAuthenticationFilter` extracts `userId` or `email` from token, loads `User` from DB, validates token and then sets authentication.
- Bearer token sai chữ ký, hết hạn, hoặc tham chiếu tài khoản không còn hoạt động trả `401` với `code=INVALID_ACCESS_TOKEN`; client phải xóa phiên cũ và yêu cầu đăng nhập lại.
- The filter constructs UserDetails with authorities both `ROLE_{NAME}` and `{NAME}` to avoid mismatch between DB roleName and Spring `hasRole()` checks.
- Always send `Authorization: Bearer <token>` on protected endpoints.


=== 20) EXAMPLES (curl & axios) ===
- Login (curl):
```
curl -X POST "http://localhost:8080/api/auth/login" -H "Content-Type: application/json" -d '{"email":"admin@example.com","password":"123456"}'
```

- Axios default header example:
```js
axios.defaults.headers.common['Authorization'] = `Bearer ${token}`;
// or per-request
axios.get('/api/admin/overview', { headers: { Authorization: `Bearer ${token}` } });
```

- Không tự tạo callback VNPay bằng chuỗi hash giả. Dùng sandbox hoặc test unit `VnPayUtilTest`; xem `docs/VNPAY_INTEGRATION.md`.


=== 21) COMMON ERRORS & TROUBLESHOOTING ===
- 401 Unauthorized: missing/invalid token or token expired. Verify token present and correct signing secret `app.jwt.secret`.
- 403 Forbidden: principal lacks required role authority. Verify JWT contains correct role claim and Authentication grants `ROLE_{NAME}` or use proper `hasAuthority` checks. Also check SecurityConfig permit rules for public endpoints.
- 500 NullPointerException when reading `paymentTime`: means some Payment rows had null `paymentTime`. Fixes:
  - Ensure code sets `paymentTime` when creating Payment (we set `.paymentTime(LocalDateTime.now())`).
  - Add `@Builder.Default` to `paymentTime` in `Payment` entity so Lombok builder fills default.
  - Backfill existing DB rows with null payment_time if necessary.
- Swagger UI `Failed to load remote configuration`: check `/v3/api-docs` response and CORS / security rules permitting access.
- VNPAY signature verification failures: ensure `vnp_SecureHash` is computed with the same sorted param encoding and HMAC-SHA512 secret as configured in `vnpay.hashSecret`.


=== 22) MAINTENANCE / DATA-FIX SUGGESTIONS ===
- Backfill payments missing `payment_time`:
  - Run SQL: `UPDATE payments SET payment_time = NOW() WHERE payment_time IS NULL;` (or a safer migration with business logic)
- Normalize roles: consider storing `role_name` without `ROLE_` prefix and adding prefix only when granting authorities, or add DB migration to add `ROLE_` prefix consistently.


=== 23) NEXT STEPS I CAN HELP WITH ===
Chọn 1 trong các việc sau, tôi sẽ thực hiện:
- A) Tạo OpenAPI (YAML) skeleton tự động dựa trên tài liệu này.
- B) Cập nhật `CorsConfig` / `SecurityConfig` để mở rộng origin dev / tạm permitAll endpoints cho test.
- C) Tạo script/migration để backfill `payment_time` cho các bản ghi hiện có.
- D) Sinh file markdown `API_DOCUMENTATION.md` chính thức (tôi đã cập nhật file này) và commit.


Nếu bạn muốn một trong các tùy chọn trên, trả lời chữ cái lựa chọn (A/B/C/D) hoặc cho biết chỉnh sửa cụ thể khác bạn muốn. Cần tôi chạy build/start server để test endpoint nào không? Hãy cho biết endpoint và tôi sẽ chạy kiểm tra log / request mẫu.
