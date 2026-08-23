# Product Service

## Trạng thái

- Port: `8083`.
- Nhận cấu hình từ Config Server.
- Hiện mới có skeleton Spring Boot và context load test.
- Chưa bổ sung controller, persistence, security, Swagger hoặc nghiệp vụ product trong đợt triển khai đến Day 3 này.

## Route dự kiến qua Gateway

```text
http://localhost:8080/products/**
```

Gateway đã có route đến `http://localhost:8083`, nhưng service chưa có API product để test end-to-end.

## Docker

Product Service chạy trực tiếp từ IDE/Maven. Docker Compose không build hoặc tạo container Java cho service này.

## Việc cần làm ở giai đoạn tiếp theo

- Xác định API product theo requirement.
- Bổ sung database/repository và nghiệp vụ.
- Thêm security/role policy phù hợp.
- Thêm Swagger và test service/controller.

