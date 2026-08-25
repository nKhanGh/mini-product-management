# Mini Product Management - tài liệu triển khai

Thư mục này ghi lại trạng thái và các thay đổi đã thực hiện cho từng service.

## Danh sách tài liệu

| Thành phần | Port | Tài liệu |
|---|---:|---|
| Config Server | 8888 | [config-server.md](config-server.md) |
| API Gateway | 8080 | [api-gateway.md](api-gateway.md) |
| Auth Service | 8081 | [auth-service.md](auth-service.md) |
| User Service | 8082 | [user-service.md](user-service.md) |
| Product Service | 8083 | [product-service.md](product-service.md) |
| Cart Service | 8084 | [cart-service.md](cart-service.md) |
| Cart - Product stock reservation saga | - | [cart-stock-reservation-saga.md](cart-stock-reservation-saga.md) |
| Docker và hạ tầng local | 4566, 27017-27020 | [infrastructure.md](infrastructure.md) |

## Trạng thái tổng quan

- Auth Service đã có register, login, refresh-token bằng cookie, JWT HS512, quản lý role và deactivate user.
- User Service đã có profile cá nhân, danh sách user cho ADMIN, đổi role và deactivate qua Feign sang Auth Service.
- API Gateway xác thực access token và route request đến các service qua port 8080.
- Swagger đã được cấu hình trực tiếp cho Auth Service và User Service.
- Config Server vẫn lấy cấu hình từ repository Git và chạy ở port 8888.
- Docker Compose chỉ chạy hạ tầng local, không tạo container cho các Java service.
- Product Service đã có CRUD, visibility, versioning và stock reservation state machine.
- Cart Service đã có add/view/remove cart, embedded outbox và consumer kết quả reservation qua SQS.
- Chi tiết consistency flow nằm trong [Cart - Product Stock Reservation Saga](cart-stock-reservation-saga.md).

## Thứ tự khởi động local

1. Chạy hạ tầng:

   ```powershell
   docker compose up -d
   ```

2. Chạy `ConfigServerApplication`.
3. Chạy `AuthServiceApplication`.
4. Chạy `UserServiceApplication`.
5. Chạy `ProductServiceApplication` và `CartServiceApplication` khi cần.
6. Chạy `ApiGatewayApplication`.

Mỗi Run Configuration trong IntelliJ nên đặt Working directory về đúng thư mục module tương ứng để ứng dụng đọc được file `.env` của module.

## URL dùng khi test

- API qua Gateway: `http://localhost:8080`
- Config Server: `http://localhost:8888`
- Auth Swagger: `http://localhost:8081/swagger-ui/index.html`
- User Swagger: `http://localhost:8082/swagger-ui/index.html`

Port `8888` chỉ phục vụ cấu hình, không phải port để gọi API nghiệp vụ. Các API nghiệp vụ đi qua Gateway ở port `8080` hoặc gọi trực tiếp service khi debug.

## JWT signer key

`api-gateway`, `auth-service` và `user-service` phải dùng cùng một biến `JWT_SIGNER_KEY`. Giá trị thật nằm trong `.env` cục bộ và không được ghi vào tài liệu hoặc commit lên Git.

