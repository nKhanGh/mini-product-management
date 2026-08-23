# Config Server

## Trạng thái

- Chạy ở port `8888`.
- Đọc cấu hình từ Git repository `https://github.com/nKhanGh/mini-product-config`.
- Nhánh mặc định là `main`.
- Có thể thay repository bằng biến môi trường `CONFIG_REPO_URI`.

## Thay đổi đã thực hiện

- Chuyển URI cấu hình Git sang dạng có thể override:

  ```yaml
  uri: ${CONFIG_REPO_URI:https://github.com/nKhanGh/mini-product-config}
  ```

- Giữ Config Server độc lập, không đưa vào Docker Compose.

## Kiểm tra cấu hình

Sau khi chạy `ConfigServerApplication`, kiểm tra:

```text
GET http://localhost:8888/api-gateway/default
GET http://localhost:8888/auth-service/default
GET http://localhost:8888/user-service/default
GET http://localhost:8888/product-service/default
GET http://localhost:8888/cart-service/default
```

Kết quả cấu hình hiện tại:

| Application | Port | Cấu hình chính |
|---|---:|---|
| api-gateway | 8080 | routes, JWT |
| auth-service | 8081 | MongoDB auth, JWT, cookie |
| user-service | 8082 | MongoDB user, JWT, Auth Service URL |
| product-service | 8083 | port |
| cart-service | 8084 | port |

## Lưu ý

- Config Server phải chạy trước các service client.
- Không dùng port `8888` để gọi `/auth/**`, `/users/**`, `/products/**` hoặc `/cart/**`.
- Không ghi signer key thật vào repository cấu hình. Các module dùng file `.env` cục bộ cho `JWT_SIGNER_KEY`.

