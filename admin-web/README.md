# BusBooking Admin

Trang quản trị React/TypeScript dùng API `/api/admin/v1`. Cần Node.js 22.12+ và npm.

1. Khởi động backend và nạp bộ SQL theo [README backend](../README.md).
2. Chạy lệnh sau từ thư mục `admin-web`.

```bash
npm ci
npm run dev
```

Mở [localhost:5173/login](http://localhost:5173/login). Tài khoản demo là `admin@busbooking.local` / `admin123`. Vite chuyển `/api` đến `http://localhost:8080`. Nếu chạy API ở địa chỉ khác, tạo `.env.local` từ [.env.example](.env.example) và đặt `VITE_API_URL` đến địa chỉ gốc của backend, ví dụ `http://localhost:8081`.

Profile `demo` có sẵn một số mẫu phục vụ xem nhanh giao diện khi dùng H2. Chạy lệnh sau từ thư mục backend nếu cần dùng profile này. Bộ SQL đầy đủ dùng profile `mysql-demo`.

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

```bash
npm run typecheck
npm run build
```
