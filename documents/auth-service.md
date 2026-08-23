# Auth Service

## Trạng thái

- Port: `8081`.
- Database: MongoDB `auth_db` ở port host `27017`.
- Swagger: `http://localhost:8081/swagger-ui/index.html`.
- Quản lý tài khoản, password, role, trạng thái active và refresh-token session.

## API public

### Register

```http
POST /auth/register
Content-Type: application/json

{
  "username": "user01",
  "email": "user01@example.com",
  "password": "123456"
}
```

- Tạo user với role mặc định `CUSTOMER` và `active=true`.
- Password được hash trước khi lưu.
- Trả access token trong body.
- Trả refresh token bằng cookie `refreshToken`.

### Login

```http
POST /auth/login
Content-Type: application/json

{
  "email": "user01@example.com",
  "password": "123456"
}
```

User bị deactivate sẽ không đăng nhập được.

### Refresh token

```http
POST /auth/refresh-token
Cookie: refreshToken=<cookie-value>
```

- Không nhận refresh token trong request body.
- Controller đọc refresh token trực tiếp từ cookie HttpOnly.
- Cookie parameter được ẩn khỏi Swagger; browser tự gửi cookie đã nhận từ register/login.
- Refresh token cũ được revoke và một session/token pair mới được tạo.
- Trong database chỉ lưu SHA-256 hash của refresh token, không lưu token thô.

Cookie development hiện có:

- `HttpOnly=true`
- `SameSite=Strict`
- `Path=/auth`
- `Secure=false`
- Max age bằng `jwt.refresh-duration`.

## API nội bộ

Các endpoint này được User Service gọi bằng Feign và yêu cầu access token:

| Method | Path | Quyền |
|---|---|---|
| GET | `/internal/users/{userId}` | chính user đó hoặc ADMIN |
| GET | `/internal/users` | ADMIN |
| PATCH | `/internal/users/{userId}/roles` | ADMIN |
| PATCH | `/internal/users/{userId}/deactivate` | ADMIN |

Body đổi role:

```json
{
  "role": "ADMIN",
  "operation": "ASSIGN"
}
```

`operation` nhận `ASSIGN` hoặc `REMOVE`. Logic hiện tại không cho thao tác trực tiếp với role `CUSTOMER`.

Sau khi đổi role hoặc deactivate, tất cả session chưa revoke của user đó được revoke. Token access đã phát vẫn chỉ hết hiệu lực theo thời gian sống JWT, nhưng login/refresh tiếp theo sẽ phản ánh trạng thái mới.

## JWT

- Thuật toán ký: HS512.
- Access token mặc định sống `900` giây.
- Refresh session mặc định sống `604800` giây.
- Claims chính:
  - `sub`: UUID của user.
  - `userId`: UUID của user.
  - `roles`: danh sách role.
  - `token_type`: `access`.
  - `jti`, `iat`, `exp`.
- Resource Server chỉ chấp nhận token có `token_type=access`.

## Thay đổi và sửa lỗi đã thực hiện

- Bổ sung JWT decoder và chuyển đổi claim `roles` thành authority dạng `ROLE_*`.
- Hoàn thiện SecurityConfig cho API public, Swagger, actuator và internal API.
- Thêm API quản lý user nội bộ để User Service không truy cập trực tiếp Auth MongoDB.
- Bổ sung role operation, DTO và service quản lý role/deactivate.
- Khi đổi role/deactivate sẽ revoke các refresh session liên quan.
- Sửa truy vấn MongoDB session theo `revokedAt=null` và thời gian hết hạn.
- Chuẩn hóa lỗi validation, authentication, authorization và lỗi nghiệp vụ.
- Tránh bọc response Swagger/actuator bằng `ApiResponse` để OpenAPI hoạt động đúng.
- Thêm Swagger/OpenAPI với bearer authentication.
- Ẩn refresh-token cookie khỏi ô nhập bắt buộc của Swagger.
- Bổ sung import `.env` cho signer key.

## Response

Response thành công thông thường được bọc dạng:

```json
{
  "code": 200,
  "message": "Success",
  "result": {}
}
```

Swagger, actuator và response lỗi không bị bọc thêm lần nữa.

## Bootstrap ADMIN khi local

Hệ thống chưa có seeder ADMIN. Sau khi register tài khoản đầu tiên, có thể gán role trực tiếp trong MongoDB local một lần. Cách dùng pipe dưới đây tránh lỗi PowerShell làm mất dấu nháy của JavaScript:

```powershell
'db.users.updateOne({email:"admin01@example.com"}, {$addToSet:{roles:"ADMIN"}})' | docker compose exec -T auth-mongodb mongosh --quiet --username root --password root --authenticationDatabase admin auth_db
```

Sau đó phải login lại để access token mới chứa `ADMIN`.

## Test đã có

- Context load test.
- Test register/login/refresh trong `AuthenticationServiceImplTest`.
- Test get users, change role và deactivate trong `AuthUserManagementServiceImplTest`.

