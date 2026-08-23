# Cart Service

## Trạng thái

- Port: `8084`.
- Nhận cấu hình từ Config Server.
- Hiện mới có skeleton Spring Boot và context load test.
- Chưa bổ sung controller, persistence, security, Swagger hoặc nghiệp vụ cart trong đợt triển khai đến Day 3 này.

## Route dự kiến qua Gateway

```text
http://localhost:8080/cart/**
```

Gateway đã có route đến `http://localhost:8084`, nhưng service chưa có API cart để test end-to-end.

## SQS local đã chuẩn bị

LocalStack tự tạo hai queue:

- `cart-add-events`
- `cart-remove-events`

Cart Service hiện chưa được nối vào các queue này; đây mới là phần hạ tầng chuẩn bị cho bước triển khai sau.

## Docker

Cart Service chạy trực tiếp từ IDE/Maven. Docker Compose không build hoặc tạo container Java cho service này.

## Việc cần làm ở giai đoạn tiếp theo

- Xác định API và model cart theo requirement.
- Kết nối SQS producer/consumer nếu đúng thiết kế nghiệp vụ.
- Bổ sung persistence, security, Swagger và test.

