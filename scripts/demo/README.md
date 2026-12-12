# Dữ liệu MySQL demo

[mysql-demo-data.sql](mysql-demo-data.sql) nạp chung dữ liệu cho admin và khách hàng sau khi Flyway đã chạy đến V15. Xem [README backend](../../README.md) để khởi động MySQL, Mailpit và backend trước khi nạp.

```bash
bash scripts/demo/load-mysql-demo.sh
```

Script dùng MySQL của Docker Compose, import dữ liệu và in kết quả từ [mysql-demo-verify.sql](mysql-demo-verify.sql). Dùng database test local mới khi nạp toàn bộ. File SQL từ chối lần nạp lại khi đã có đơn `DEMO-BK-*` để giữ dữ liệu phát sinh trong quá trình test. Khởi động lại backend profile `mysql-demo` sau khi import để tạo QR có chữ ký cho các vé mẫu đã phát hành.

- Admin dùng `admin@busbooking.local` / `admin123`.
- Khách hàng dùng `lan.anh@example.com` / `demo1234`. Đơn `DEMO-BK-001` có thanh toán thành công và hai vé.
- Nhân viên dùng `ops.manager@busbooking.local`, `dispatcher.sgn@busbooking.local`, `cashier.dlt@busbooking.local` hoặc `support@busbooking.local`. Mật khẩu chung là `demo1234`.

Bộ dữ liệu có chi nhánh, bến, xe, ghế, tài xế, lịch làm việc và bảo trì. Các tuyến và chuyến có ghế trống, ghế đang giữ và ghế đã bán. Phần bán hàng có khách hàng, khuyến mãi, 15 đơn ở nhiều trạng thái, thanh toán, vé, hóa đơn, hoàn tiền và yêu cầu hỗ trợ. Ghế giữ trong dữ liệu sẽ hết hạn theo thời gian.

## Làm mới lịch chuyến

Chạy lệnh này tại thư mục backend sau khi nạp bộ SQL demo. Script tạo khoảng 10 chuyến mở bán cho mỗi chiều tuyến, từ hôm nay đến 7 ngày sau theo giờ Việt Nam.

```bash
docker compose exec -T mysql sh -c 'exec mysql --table --default-character-set=utf8mb4 -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"' < scripts/demo/refresh-demo-schedules.sql
```

Mỗi chuyến mới có 16 ghế và tài xế được phân công. Mã chuyến gắn với ngày khởi hành và chiều tuyến, nên lần chạy sau dùng lại các chuyến còn trong khoảng ngày và bổ sung các ngày mới. Các chuyến và đơn hiện có được giữ nguyên.
