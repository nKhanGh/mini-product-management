# API Gateway

## Trạng thái

- Port: `8080`.
- Gateway là điểm vào chung cho API nghiệp vụ.
- Cấu hình route được lấy từ Config Server.

## Route hiện tại

| Path | Service đích |
|---|---|
| `/auth/**` | `http://localhost:8081` |
| `/users/**` | `http://localhost:8082` |
| `/products/**` | `http://localhost:8083` |
| `/cart/**` | `http://localhost:8084` |

Ví dụ gọi qua Gateway:

```text
POST http://localhost:8080/auth/login
GET  http://localhost:8080/users/me
GET  http://localhost:8080/users
```

## Thay đổi đã thực hiện

- Bổ sung OAuth2 Resource Server để Gateway giải mã JWT.
- Xác thực chữ ký HS512 bằng cùng `JWT_SIGNER_KEY` với Auth Service.
- Bổ sung validator chỉ chấp nhận JWT có claim `token_type=access`.
- Cho phép public:
  - `POST /auth/register`
  - `POST /auth/login`
  - `POST /auth/refresh-token`
  - `GET /actuator/health`
  - mọi request `OPTIONS` phục vụ CORS/preflight
- Các route còn lại yêu cầu header `Authorization: Bearer <access-token>`.
- Chuẩn hóa response lỗi xác thực:
  - `401` khi thiếu, sai hoặc hết hạn token.
  - `403` khi token hợp lệ nhưng không đủ quyền.
- Bổ sung import file `.env` cục bộ để lấy signer key.

## Luồng quyền

Gateway chỉ kiểm tra token có hợp lệ hay không. Quyền chi tiết như `ADMIN` được kiểm tra tiếp tại User Service/Auth Service bằng method security.

Role nằm trong claim `roles` của JWT. Sau khi role trong database thay đổi, token cũ không tự cập nhật; user phải đăng nhập lại để nhận access token mới.

## Test nhanh

1. Gọi API private không có token, kỳ vọng `401`:

   ```text
   GET http://localhost:8080/users/me
   ```

2. Login qua `POST http://localhost:8080/auth/login`.
3. Lấy `result.accessToken` trong response.
4. Gọi lại với header:

   ```http
   Authorization: Bearer <access-token>
   ```

## Lưu ý Swagger

Gateway hiện route API nghiệp vụ, chưa aggregate Swagger UI. Dùng Swagger trực tiếp tại Auth Service và User Service.

