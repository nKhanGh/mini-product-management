# Docker và hạ tầng local

## Phạm vi Docker Compose

Docker Compose chỉ chạy các dependency hạ tầng:

| Container | Image | Port host | Mục đích |
|---|---|---:|---|
| `mini-product-localstack` | `localstack/localstack:4.14.0` | 4566 | SQS local |
| `mini-product-auth-mongodb` | `mongo:7.0` | 27017 | `auth_db` |
| `mini-product-user-mongodb` | `mongo:7.0` | 27018 | `user_db` |
| `mini-product-product-mongodb` | `mongo:7.0` | 27019 | `product_db` |
| `mini-product-cart-mongodb` | `mongo:7.0` | 27020 | `cart_db` |

Không có container hoặc image cho API Gateway, Config Server, Auth, User, Product hay Cart Service. Các Java service chạy trực tiếp từ IntelliJ/Maven.

## Lệnh sử dụng

Khởi động:

```powershell
docker compose up -d
```

Kiểm tra trạng thái:

```powershell
docker compose ps
```

Xem log:

```powershell
docker compose logs -f
```

Dừng và xóa container/network, vẫn giữ volume dữ liệu:

```powershell
docker compose down
```

## MongoDB

- Auth MongoDB:
  - host: `localhost:27017`
  - database: `auth_db`
  - authentication database: `admin`
- User MongoDB:
  - host: `localhost:27018`
  - database: `user_db`
  - authentication database: `admin`
- Product MongoDB:
  - host: `localhost:27019`
  - database: `product_db`
  - authentication database: `admin`
- Cart MongoDB:
  - host: `localhost:27020`
  - database: `cart_db`
  - authentication database: `admin`

Dữ liệu được giữ trong named volumes:

- `auth-mongo-data`
- `user-mongo-data`
- `product-mongo-data`
- `cart-mongo-data`

Không dùng `docker compose down -v` nếu muốn giữ dữ liệu local, vì tùy chọn `-v` xóa cả hai volume.

## LocalStack SQS

Script `localstack/init-sqs.sh` chạy khi LocalStack ready và tạo:

- `cart-add-events`
- `cart-remove-events`
- `stock-reservation-results`

Mỗi queue chính có một DLQ hậu tố `-dlq` và `maxReceiveCount=5`.
Chi tiết flow và event contract xem
[Cart - Product Stock Reservation Saga](cart-stock-reservation-saga.md).

Kiểm tra health:

```text
GET http://localhost:4566/_localstack/health
```

## Healthcheck

- MongoDB dùng `db.adminCommand('ping')`.
- LocalStack dùng endpoint `/_localstack/health`.
- Interval `10s`, timeout `5s`, retry tối đa `10` lần.

