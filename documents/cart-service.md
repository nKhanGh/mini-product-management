# Cart Service

## Trạng thái

- Port: `8084`.
- Nhận cấu hình từ Config Server.
- Đã có API add, view và remove item cho `CUSTOMER`.
- Dữ liệu Cart được lưu trong MongoDB riêng tại port `27020`.
- Stock reservation dùng SQS saga, embedded outbox và result consumer.
- Chi tiết event/state/retry xem [Cart - Product Stock Reservation Saga](cart-stock-reservation-saga.md).

## Route dự kiến qua Gateway

```text
http://localhost:8080/cart/**
```

Gateway route request `/cart/**` đến `http://localhost:8084`.

## SQS local đã chuẩn bị

LocalStack tự tạo ba queue chính:

- `cart-add-events`
- `cart-remove-events`
- `stock-reservation-results`

Mỗi queue có một DLQ hậu tố `-dlq`. Cart Service publish command add/remove và
consume result `STOCK_RESERVED`, `STOCK_REJECTED`, `STOCK_RELEASED`.

## Docker

Cart Service chạy trực tiếp từ IDE/Maven. Docker Compose không build hoặc tạo container Java cho service này.

## Việc cần làm ở giai đoạn tiếp theo

- Viết migration hoặc xóa Cart legacy chưa có `reservationId`.
- Chạy integration test đồng thời cho add/remove và kiểm tra DLQ.
- Bổ sung cơ chế frontend cập nhật trạng thái `PENDING` thành `CONFIRMED`.

