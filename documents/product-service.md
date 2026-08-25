# Product Service

## Trạng thái

- Port: `8083`.
- Nhận cấu hình từ Config Server.
- Đã có CRUD, visibility, versioning và kiểm tra stock.
- Dữ liệu Product được lưu trong MongoDB riêng tại port `27019`.
- Product Service là nguồn dữ liệu có thẩm quyền cho stock reservation.
- Chi tiết event/state/retry xem [Cart - Product Stock Reservation Saga](cart-stock-reservation-saga.md).

## Route dự kiến qua Gateway

```text
http://localhost:8080/products/**
```

Gateway route request `/products/**` đến `http://localhost:8083`.

## Docker

Product Service chạy trực tiếp từ IDE/Maven. Docker Compose không build hoặc tạo container Java cho service này.

## Việc cần làm ở giai đoạn tiếp theo

- Bổ sung integration test với LocalStack và Cart Service.
- Theo dõi DLQ và bổ sung quy trình replay message.
- Lập chính sách dọn reservation terminal sau thời gian lưu giữ SQS.

