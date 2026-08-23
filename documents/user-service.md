# User Service

## Trạng thái

- Port: `8082`.
- Database: MongoDB `user_db` ở port host `27018`.
- Swagger: `http://localhost:8082/swagger-ui/index.html`.
- Lưu dữ liệu profile; dữ liệu xác thực, email, username, role và active được lấy từ Auth Service.

## API

| Method | Path | Quyền | Chức năng |
|---|---|---|---|
| GET | `/users/me` | CUSTOMER hoặc ADMIN | Xem profile hiện tại |
| PUT | `/users/me` | CUSTOMER hoặc ADMIN | Cập nhật name/avatar |
| GET | `/users` | ADMIN | Xem toàn bộ user |
| PATCH | `/users/{userId}/roles` | ADMIN | Gán hoặc gỡ role |
| PATCH | `/users/{userId}/deactivate` | ADMIN | Vô hiệu hóa user |

Body cập nhật profile:

```json
{
  "name": "Nguyen Van A",
  "avatar": "https://example.com/avatar.png"
}
```

Body đổi role:

```json
{
  "role": "ADMIN",
  "operation": "ASSIGN"
}
```

Gỡ role dùng:

```json
{
  "role": "ADMIN",
  "operation": "REMOVE"
}
```

## Luồng dữ liệu

- `/users/me` lấy `userId` từ JWT, gọi Auth Service để lấy auth user, rồi ghép với profile trong `user_db`.
- Nếu profile chưa tồn tại, User Service tự tạo profile rỗng cho user.
- `/users` gọi Auth Service lấy danh sách auth user, sau đó ghép profile theo `userId`.
- Đổi role và deactivate được chuyển tiếp sang internal API của Auth Service.
- User Service không đọc/ghi trực tiếp collection user của Auth Service.

## Feign client

`AuthServiceClient` gọi `http://localhost:8081` theo cấu hình `services.auth.url`:

| Feign method | Upstream endpoint |
|---|---|
| `getUser` | `GET /internal/users/{userId}` |
| `getUsers` | `GET /internal/users` |
| `changeRole` | `PATCH /internal/users/{userId}/roles` |
| `deactivate` | `PATCH /internal/users/{userId}/deactivate` |

`FeignConfig` relay nguyên bearer access token từ request hiện tại sang Auth Service. Nhờ đó Auth Service vẫn tự kiểm tra quyền của lời gọi nội bộ.

## Lỗi PATCH 502 đã sửa

Triệu chứng trước đây:

- Feign GET chạy được.
- Đổi role/deactivate bằng PATCH trả `502 UPSTREAM_502`.

Nguyên nhân là Feign rơi về HTTP client mặc định của JDK, không gửi được PATCH. Đã bổ sung dependency `io.github.openfeign:feign-hc5`, để Feign dùng Apache HttpClient 5 hỗ trợ PATCH.

Sau khi thay dependency cần stop/run lại `UserServiceApplication`; chỉ reload Swagger là chưa đủ.

## Security và JWT

- Tất cả API nghiệp vụ yêu cầu JWT.
- Claim `roles` được chuyển thành `ROLE_CUSTOMER`, `ROLE_ADMIN` để `@PreAuthorize` hoạt động.
- Token phải có `token_type=access`.
- Swagger và actuator health được public.
- `GET /users/me` hiển thị role lấy mới nhất từ Auth Service, nhưng quyền truy cập endpoint được kiểm tra từ role trong JWT. Vì vậy sau khi role đổi phải login lại và thay token trong Swagger.

## Xử lý lỗi upstream

- Nếu Auth Service trả status từ `400` đến `599`, User Service giữ nguyên HTTP status và cố gắng giữ `code/message` của upstream.
- Nếu Feign lỗi trước khi nhận được HTTP response, User Service trả `502` với code `UPSTREAM_502`.
- Validation, access denied và lỗi nghiệp vụ có response thống nhất.

## Thay đổi đã thực hiện

- Hoàn thiện toàn bộ model, repository, DTO, service và controller cho profile/user administration.
- Bổ sung OAuth2 Resource Server, JWT decoder, role converter và access-token validator.
- Bổ sung OpenFeign và bearer-token relay.
- Bổ sung Apache HC5 adapter cho các Feign PATCH request.
- Bổ sung global response wrapper và exception handler, bao gồm lỗi Feign.
- Thêm Swagger/OpenAPI bearer authentication.
- Bổ sung import `.env` cho signer key.

## Test đã có

- Context load test.
- Test nghiệp vụ trong `UserServiceImplTest`.
- Test ánh xạ lỗi Feign/upstream trong `GlobalExceptionHandlerTest`.
- Bộ test User Service đã chạy thành công sau khi thêm `feign-hc5`.

