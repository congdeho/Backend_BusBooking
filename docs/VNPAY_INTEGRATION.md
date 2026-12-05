# Tích hợp VNPay

Backend đã triển khai luồng VNPay 2.1.0 với HMAC-SHA512, giao dịch `PENDING` trước redirect,
đối chiếu số tiền và IPN idempotent. Trong môi trường triển khai, IPN xác nhận giao dịch và
Return URL hiển thị trạng thái đã lưu.

Tài liệu tham chiếu: [VNPay Sandbox - Thanh toán Pay](https://sandbox.vnpayment.vn/apis/docs/thanh-toan-pay/pay.html),
[Query/Refund](https://sandbox.vnpayment.vn/apis/docs/truy-van-hoan-tien/querydr&refund.html) và
[FAQ](https://sandbox.vnpayment.vn/apis/docs/faqs/).

Trang [Mô tả thư viện thành phần VOP](https://vop-docs.vnpay.vn/docs/component%2Fthu-vien-thanh-phan%2Fmo-ta-thu-vien-thanh-phan)
giải thích bộ component VNMF cho MiniApp. BusBooking dùng cổng PAY cho luồng chuyển hướng
thanh toán trên web.

## Việc cần làm thủ công

1. Đăng ký [merchant Sandbox](https://sandbox.vnpayment.vn/devreg/) và lấy `vnp_TmnCode`,
   `vnp_HashSecret` VNPay cấp cho website.
2. Tạo hoặc mở file `.env.local` ngay cạnh `pom.xml` và điền các giá trị, mỗi dòng theo dạng
   `TÊN_BIẾN=giá_trị`, không dùng `export` hoặc dấu nháy.

   ```dotenv
   VNPAY_TMN_CODE=<mã website sandbox>
   VNPAY_HASH_SECRET=<chuỗi bí mật sandbox>
   VNPAY_BASE_URL=https://sandbox.vnpayment.vn/paymentv2/vpcpay.html
   VNPAY_RETURN_URL=http://localhost:3000/payment/result
   ```

   Khởi động lại backend từ thư mục dự án. Profile `mysql-demo` tự nạp `.env` và
   `.env.local`. Nếu dùng IntelliJ, đặt **Working directory** thành thư mục có `pom.xml`.
   Biến môi trường của tiến trình được ưu tiên hơn file. File `.env.local` đã được Git bỏ qua.

3. Để thử IPN server-to-server, đăng ký URL nhận IPN công khai ở phía VNPay:

   ```text
   https://<public-backend-domain>/api/payments/vnpay/ipn
   ```

   Máy chủ VNPay cần kết nối được vào URL này qua HTTPS khi chạy staging hoặc production.
   Để demo trên cùng máy, profile `mysql-demo` có thể xử lý kết quả đã ký khi trình duyệt quay
   về Return URL. Cách này cần merchant Sandbox hợp lệ và người dùng quay lại client.
4. Khi triển khai, chọn profile phù hợp và đặt mã merchant, secret, URL cổng thanh toán
   và Return URL qua biến môi trường của hạ tầng. Đăng ký lại Return/IPN URL HTTPS chính thức.

Không commit `VNPAY_HASH_SECRET`, không log URL thanh toán đầy đủ hoặc secure hash. Nếu secret cũ
từng xuất hiện trong Git/log, phải tạo secret mới trên portal VNPay.

## Luồng đã triển khai

1. Client gọi `POST /api/payments/checkout` với `bookingId`.
2. Backend khóa booking, lấy số tiền từ database, tạo Payment `PENDING`, sinh `vnp_TxnRef` chữ và số
   duy nhất và trả `paymentUrl` đã ký.
3. Client chuyển trình duyệt đến `paymentUrl`.
4. VNPay gọi `GET /api/payments/vnpay/ipn`. Backend kiểm tra chữ ký, merchant, reference, số tiền và
   trạng thái trước khi xác nhận booking, phát hành vé, tạo hóa đơn và thông báo.
5. VNPay redirect trình duyệt về `VNPAY_RETURN_URL`. Trang kết quả hỏi backend và chờ trong
   thời gian ngắn nếu IPN đến sau Return. Profile `mysql-demo` dùng cùng quy trình xử lý giao
   dịch với IPN sau khi xác minh chữ ký, mã merchant và số tiền.

## Mã phản hồi IPN

- `00`: xử lý thành công.
- `01`: không tìm thấy giao dịch.
- `02`: giao dịch đã được xử lý trước đó.
- `04`: số tiền không khớp.
- `97`: chữ ký hoặc merchant không hợp lệ.
- `99`: giao dịch cần đối soát hoặc có lỗi xử lý.

VNPay có thể gửi lại IPN, do đó không được bỏ khóa giao dịch hoặc cơ chế kiểm tra trạng thái.

Khi VNPay xác nhận thất bại, backend chuyển booking chờ thanh toán thành `EXPIRED` và trả ghế vào tồn kho. Giao dịch có dấu hiệu cần đối soát hoặc đến sau khi booking đã đóng được trả `99`. Kiểm tra trên portal merchant trước khi xử lý thủ công.

Sau khi xác nhận thành công và commit database, hệ thống gửi vé điện tử kèm QR ký số. Profile `mysql-demo` dùng Mailpit tại `http://localhost:8025` để kiểm tra email. Với SMTP thật, cấu hình `MAIL_USERNAME`, `MAIL_PASSWORD` và `MAIL_FROM` nếu địa chỉ gửi khác username.

## Migration và kiểm tra

- Flyway tự chạy `V14__harden_vnpay_transactions.sql`.
- Backup database trước rollout.
- Chạy `scripts/migrations/V14_verify.sql` trước/sau migration và đối chiếu số payment cùng tổng tiền.
- `scripts/migrations/V14_rollback.sql` chỉ dùng trong cửa sổ rollback có kiểm soát; rollback sẽ xóa
  metadata VNPay mới phát sinh sau migration.
