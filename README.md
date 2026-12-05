# BusBooking Backend

Backend Spring Boot cho hệ thống đặt vé xe khách. Repo này có REST API, WebSocket giữ ghế, Flyway migrations, dữ liệu MySQL demo và trang quản trị `admin-web`. Giao diện khách hàng nằm trong repo [Frontend_BusBooking](https://github.com/congdeho/Frontend_BusBooking/tree/main).

## Yêu cầu

- JDK 17 và Docker có Docker Compose v2. Maven Wrapper có sẵn trong repo.
- Node.js 22.12+ và npm để chạy hai giao diện.
- Các cổng mặc định gồm API `8080`, MySQL `3307`, Mailpit `1025` và `8025`, admin `5173`, client `3000`.

## Chạy backend và nạp dữ liệu test

```bash
git clone -b main https://github.com/congdeho/Backend_BusBooking.git
cd Backend_BusBooking
docker compose up -d --wait mysql mailpit
./mvnw spring-boot:run -Dspring-boot.run.profiles=mysql-demo
```

Khi backend đã khởi động và Flyway áp dụng hết migrations đến V15, dừng backend bằng Ctrl+C. Nạp dữ liệu rồi chạy lại để backend tạo mã QR có chữ ký cho vé mẫu.

```bash
bash scripts/demo/load-mysql-demo.sh
./mvnw spring-boot:run -Dspring-boot.run.profiles=mysql-demo
```

File [mysql-demo-data.sql](scripts/demo/mysql-demo-data.sql) chứa dữ liệu dùng chung cho admin và client. Dùng một database MySQL local mới cho mỗi lần nạp bộ dữ liệu. Để import bằng MySQL client khác, chọn schema đã chạy Flyway, chạy file SQL đó rồi chạy [mysql-demo-verify.sql](scripts/demo/mysql-demo-verify.sql). Xem [hướng dẫn dữ liệu demo](scripts/demo/README.md) để biết cách tạo thêm lịch khởi hành theo ngày.

- Swagger UI ở [localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html).
- Trạng thái API ở [localhost:8080/actuator/health](http://localhost:8080/actuator/health).
- Email gửi trong môi trường demo xem ở [localhost:8025](http://localhost:8025).

## Chạy giao diện quản trị

Mở terminal mới tại thư mục backend.

```bash
cd admin-web
npm ci
npm run dev
```

Mở [localhost:5173/login](http://localhost:5173/login) và đăng nhập bằng `admin@busbooking.local` / `admin123`. Vite chuyển các yêu cầu `/api` đến backend cổng 8080. Xem thêm [README của admin-web](admin-web/README.md).

## Chạy giao diện khách hàng

Mở terminal mới tại thư mục cha của backend.

```bash
git clone -b main https://github.com/congdeho/Frontend_BusBooking.git
cd Frontend_BusBooking
npm ci
cp .env.example .env.local
npm run dev
```

Mở [localhost:3000/login](http://localhost:3000/login) và đăng nhập bằng `lan.anh@example.com` / `demo1234`. Tìm tuyến TP.HCM → Đà Lạt và xem chuyến, sơ đồ ghế, lịch sử đặt vé và mã QR của đơn `DEMO-BK-001`. Trong admin, tìm cùng mã đơn ở mục Đặt vé để kiểm tra trạng thái và ghế. Mã khuyến mãi mẫu là `DEMO10`.

## Cấu hình và kiểm tra

Profile `mysql-demo` dùng MySQL và Mailpit của Compose. Khi đổi cổng host của MySQL, đặt `MYSQL_PORT` cho Compose và `DB_URL` tương ứng cho backend. Dùng [.env.example](.env.example) để tham khảo các biến cấu hình. Khai báo biến qua môi trường hoặc file `.env.local` được Git bỏ qua. Google Sign-In và thanh toán mới qua VNPay Sandbox cần thông tin cấu hình riêng. Các giao dịch đã nạp từ SQL có sẵn để kiểm tra màn hình thanh toán, vé và báo cáo.

### Gửi email vé qua Gmail

Để gửi vào hộp thư thật, bật Xác minh 2 bước và tạo Mật khẩu ứng dụng cho Gmail dùng để gửi. Thêm các giá trị sau vào `.env.local` cạnh `pom.xml`, sau đó khởi động lại backend với profile `mysql-demo`. [Hướng dẫn Mật khẩu ứng dụng của Google](https://support.google.com/mail/answer/185833?hl=vi)

```dotenv
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_SMTP_AUTH=true
MAIL_SMTP_STARTTLS=true
MAIL_USERNAME=<dia-chi-gmail-gui>
MAIL_PASSWORD=<mat-khau-ung-dung>
MAIL_FROM=<dia-chi-gmail-gui>
```

Sau mỗi giao dịch được xác nhận thành công, BusBooking gửi vé tới email của tài khoản đặt vé. Mã QR xuất hiện trong thư và có file PNG đính kèm. Dùng hộp thư của mình khi kiểm thử gửi thật và giữ Mật khẩu ứng dụng trong cấu hình local.

### Chạy kiểm thử

```bash
./mvnw test
./mvnw verify
cd admin-web
npm run typecheck
npm run build
```

Tài liệu REST và WebSocket nằm trong [API_DOCUMENTATION.md](API_DOCUMENTATION.md).
