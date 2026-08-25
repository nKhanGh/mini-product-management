# Cart - Product Stock Reservation Saga

## 1. Mục tiêu

Cart Service và Product Service trao đổi thay đổi tồn kho bất đồng bộ qua SQS.
Thiết kế hiện tại dùng reservation saga và embedded outbox để xử lý các trường hợp:

- Hai request cùng đọc một giá trị `stockQuantity` cũ.
- Cart đã được lưu nhưng tiến trình chết trước khi gửi SQS.
- SQS giao cùng một message nhiều lần.
- `CART_REMOVE` được xử lý trước `CART_ADD` do hai queue độc lập.
- Product từ chối giữ hàng nhưng Cart đã có item ở trạng thái chờ.
- CRUD thông thường ghi đè một atomic stock update bằng document cũ.

Product Service là nguồn dữ liệu có thẩm quyền đối với tồn kho. Việc kiểm tra stock
qua REST trong Cart Service chỉ có tác dụng fail-fast; quyết định giữ hàng cuối cùng
được thực hiện atomically tại Product Service.

## 2. Thành phần

| Thành phần | Trách nhiệm |
|---|---|
| `SagaCartServiceImpl` | Tạo reservation, cập nhật Cart và ghi command outbox trong cùng một lần save |
| `CartOutboxRelay` | Relay command trong Cart outbox sang queue add/remove |
| `CartStockEventConsumer` | Poll command queue và chuyển event cho Product reservation handler |
| `ReservationStockEventHandler` | Thay đổi stock, reservation state và result outbox bằng atomic MongoDB update |
| `StockResultOutboxRelay` | Relay kết quả reservation từ Product sang result queue |
| `StockResultConsumer` | Poll result queue tại Cart Service |
| `StockResultHandler` | Chuyển Cart reservation sang trạng thái cuối hoặc loại quantity bị từ chối |

## 3. Queue

| Queue | Producer | Consumer | Nội dung |
|---|---|---|---|
| `cart-add-events` | Cart Service | Product Service | Yêu cầu giữ stock |
| `cart-remove-events` | Cart Service | Product Service | Yêu cầu giải phóng reservation |
| `stock-reservation-results` | Product Service | Cart Service | Kết quả giữ hoặc giải phóng stock |

Mỗi queue có một DLQ tương ứng:

- `cart-add-events-dlq`
- `cart-remove-events-dlq`
- `stock-reservation-results-dlq`

`maxReceiveCount` được đặt là `5`. Consumer chỉ xóa message sau khi xử lý thành
công. Lỗi parse, lỗi hạ tầng hoặc exception chưa xử lý sẽ khiến message xuất hiện
lại sau visibility timeout và cuối cùng được chuyển sang DLQ.

## 4. Event contract

### 4.1 Cart stock command

```json
{
  "eventId": "uuid",
  "reservationId": "uuid",
  "productId": "uuid",
  "quantity": 2,
  "userId": "uuid",
  "eventType": "CART_ADD",
  "occurredAt": "2026-08-25T10:00:00Z"
}
```

`eventType` nhận một trong hai giá trị:

- `CART_ADD`
- `CART_REMOVE`

`reservationId` là định danh nghiệp vụ của lần giữ hàng. Event remove phải tham
chiếu lại đúng `reservationId` đã được tạo khi add. `eventId` định danh lần gửi
command và được giữ nguyên khi outbox relay retry.

### 4.2 Stock result event

```json
{
  "resultEventId": "uuid",
  "reservationId": "uuid",
  "productId": "uuid",
  "userId": "uuid",
  "quantity": 2,
  "resultType": "STOCK_RESERVED",
  "reason": null,
  "occurredAt": "2026-08-25T10:00:01Z"
}
```

`resultType` nhận một trong các giá trị:

- `STOCK_RESERVED`: Product đã trừ stock và giữ hàng thành công.
- `STOCK_REJECTED`: Không đủ stock hoặc product không còn khả dụng.
- `STOCK_RELEASED`: Reservation đã được giải phóng hoặc hủy an toàn.

## 5. Reservation state

### 5.1 Trạng thái tại Cart Service

| Trạng thái | Ý nghĩa |
|---|---|
| `PENDING` | Cart đã lưu request và command outbox, chưa nhận kết quả Product |
| `RESERVED` | Product đã xác nhận giữ stock |
| `PENDING_RELEASE` | User đã remove item, Cart đang chờ Product giải phóng reservation |

`CartItemResponse.reservationStatus` trả về:

- `PENDING` nếu item còn ít nhất một reservation đang chờ.
- `CONFIRMED` nếu tất cả reservation đang hiển thị đã được xác nhận.
- `LEGACY` nếu document Cart cũ chưa có reservation ledger.

### 5.2 Trạng thái tại Product Service

| Trạng thái | Ý nghĩa |
|---|---|
| `RESERVED` | Stock đã được trừ cho reservation |
| `REJECTED` | Yêu cầu giữ hàng bị từ chối, stock không đổi |
| `RELEASED` | Reservation từng thành công đã được giải phóng và stock đã được cộng lại |
| `CANCELLED` | Remove đến trước add, hoặc một reservation bị từ chối sau đó được remove |

Các chuyển trạng thái quan trọng:

```text
CART_ADD đủ stock:          chưa tồn tại -> RESERVED  và stock -= quantity
CART_ADD thiếu stock:       chưa tồn tại -> REJECTED  và stock không đổi
CART_REMOVE sau reserve:    RESERVED -> RELEASED      và stock += quantity
CART_REMOVE đến trước add:  chưa tồn tại -> CANCELLED và stock không đổi
CART_ADD đến sau remove:    CANCELLED -> CANCELLED    và stock không đổi
Duplicate event:            giữ nguyên trạng thái     và stock không đổi
```

## 6. Embedded outbox và tính nhất quán

Cart command outbox nằm trong document `Cart`. Product result outbox nằm trong
document `Product`.

- Cart item/reservation và command outbox được ghi trong cùng một `save`.
- Stock, Product reservation và result outbox được thay đổi trong cùng một atomic
  MongoDB update.
- Relay gửi SQS trước, sau đó `$pull` event khỏi outbox.
- Nếu relay chết sau khi gửi nhưng trước `$pull`, event sẽ được gửi lại. Handler
  nhận biết reservation đã tồn tại và bỏ qua duplicate.
- Các MongoTemplate update trực tiếp đều tăng `lockVersion`. Một repository save
  dựa trên document cũ sẽ nhận optimistic-lock conflict thay vì ghi đè stock hoặc
  outbox.

Hệ thống cung cấp at-least-once delivery kết hợp với idempotent processing; không
phụ thuộc vào exactly-once delivery của SQS.

## 7. Flow add item

1. Cart gọi Product API để kiểm tra product public và fail-fast nếu snapshot stock
   đã không đủ.
2. Cart tạo `reservationId`, thêm quantity với trạng thái `PENDING` và ghi
   `CART_ADD` vào embedded outbox.
3. API trả Cart có `reservationStatus=PENDING`.
4. `CartOutboxRelay` gửi command sang `cart-add-events`.
5. Product atomically kiểm tra stock và reservation ID:
   - Đủ stock: trừ stock, lưu `RESERVED`, ghi `STOCK_RESERVED` vào result outbox.
   - Không đủ: lưu `REJECTED`, không đổi stock, ghi `STOCK_REJECTED`.
6. Result được relay qua `stock-reservation-results`.
7. Cart nhận kết quả:
   - `STOCK_RESERVED`: chuyển `PENDING` thành `RESERVED`.
   - `STOCK_REJECTED`: trừ pending quantity khỏi Cart và xóa reservation.

```mermaid
sequenceDiagram
    title Add item with alternative flows
    participant User
    participant CartAPI
    participant ProductAPI
    participant CartDB
    participant CartOutboxRelay
    participant AddQueue
    participant ProductConsumer
    participant ProductDB
    participant ResultOutboxRelay
    participant ResultQueue
    participant CartResultConsumer

    User->>CartAPI: POST /cart/items
    CartAPI->>ProductAPI: GET product snapshot
    ProductAPI-->>CartAPI: Product snapshot or error

    alt Product missing or unavailable
        CartAPI-->>User: 404 or 400
    else Snapshot stock insufficient
        CartAPI-->>User: 400 INSUFFICIENT_STOCK
    else Snapshot acceptable
        CartAPI->>CartDB: Save PENDING and command outbox
        CartAPI-->>User: Cart with PENDING status
        CartOutboxRelay->>CartDB: Read pending command
        CartOutboxRelay-)AddQueue: CART_ADD
        AddQueue-)ProductConsumer: Reservation command
        ProductConsumer->>ProductDB: Atomic reservation attempt

        alt Stock sufficient at consume time
            ProductDB-->>ProductConsumer: RESERVED and result outbox
            ProductConsumer->>AddQueue: Delete command message
            ResultOutboxRelay->>ProductDB: Read STOCK_RESERVED
            ResultOutboxRelay-)ResultQueue: STOCK_RESERVED
            ResultQueue-)CartResultConsumer: Reservation confirmed
            CartResultConsumer->>CartDB: PENDING to RESERVED
        else Business rejection
            ProductDB-->>ProductConsumer: REJECTED and result outbox
            ProductConsumer->>AddQueue: Delete command message
            ResultOutboxRelay->>ProductDB: Read STOCK_REJECTED
            ResultOutboxRelay-)ResultQueue: STOCK_REJECTED
            ResultQueue-)CartResultConsumer: Reservation rejected
            CartResultConsumer->>CartDB: Remove pending quantity
        else Duplicate reservation
            ProductDB-->>ProductConsumer: Existing reservation state
            ProductConsumer->>AddQueue: Delete duplicate command
        else Technical processing failure
            ProductDB-->>ProductConsumer: Exception
            ProductConsumer-->>AddQueue: Keep message for retry or DLQ
        end
    end
```

## 8. Flow remove item

1. Cart tìm tất cả reservation thuộc item.
2. Cart chuyển chúng sang `PENDING_RELEASE`, đặt quantity hiển thị bằng `0` và ghi
   một `CART_REMOVE` cho mỗi `reservationId` vào outbox.
3. Item biến mất khỏi response ngay, nhưng reservation vẫn được giữ nội bộ cho đến
   khi có kết quả Product.
4. Product xử lý remove atomically:
   - Nếu reservation là `RESERVED`: chuyển thành `RELEASED` và cộng stock đúng một lần.
   - Nếu reservation chưa tồn tại: tạo `CANCELLED`, không cộng stock.
   - Nếu đã `RELEASED` hoặc `CANCELLED`: bỏ qua duplicate.
5. Product phát `STOCK_RELEASED`; Cart xóa reservation nội bộ khi nhận kết quả.

```mermaid
sequenceDiagram
    title Remove item with alternative flows
    participant User
    participant CartAPI
    participant CartDB
    participant CartOutboxRelay
    participant RemoveQueue
    participant ProductConsumer
    participant ProductDB
    participant ResultOutboxRelay
    participant ResultQueue
    participant CartResultConsumer

    User->>CartAPI: DELETE /cart/items/productId
    CartAPI->>CartDB: Find cart item and reservations

    alt Cart or item not found
        CartDB-->>CartAPI: Missing cart data
        CartAPI-->>User: 404 NOT_FOUND
    else Legacy item without reservationId
        CartDB-->>CartAPI: Legacy cart item
        CartAPI-->>User: 409 MIGRATION_REQUIRED
    else Reservations available
        CartAPI->>CartDB: Save PENDING_RELEASE and outbox
        CartAPI-->>User: Cart without removed item
        CartOutboxRelay->>CartDB: Read release commands
        CartOutboxRelay-)RemoveQueue: CART_REMOVE per reservation
        RemoveQueue-)ProductConsumer: Release command
        ProductConsumer->>ProductDB: Atomic release attempt

        alt Reservation is RESERVED
            ProductDB-->>ProductConsumer: RELEASED and stock incremented
            ProductConsumer->>RemoveQueue: Delete command message
            ResultOutboxRelay->>ProductDB: Read STOCK_RELEASED
            ResultOutboxRelay-)ResultQueue: STOCK_RELEASED
            ResultQueue-)CartResultConsumer: Release confirmed
            CartResultConsumer->>CartDB: Remove reservation metadata
        else Reservation is REJECTED or missing
            ProductDB-->>ProductConsumer: CANCELLED and stock unchanged
            ProductConsumer->>RemoveQueue: Delete command message
            ResultOutboxRelay->>ProductDB: Read STOCK_RELEASED
            ResultOutboxRelay-)ResultQueue: STOCK_RELEASED
            ResultQueue-)CartResultConsumer: Cancellation confirmed
            CartResultConsumer->>CartDB: Remove reservation metadata
        else Reservation already RELEASED or CANCELLED
            ProductDB-->>ProductConsumer: Duplicate ignored
            ProductConsumer->>RemoveQueue: Delete duplicate command
        else Technical processing failure
            ProductDB-->>ProductConsumer: Exception
            ProductConsumer-->>RemoveQueue: Keep message for retry or DLQ
        end
    end
```

## 9. Retry và lỗi nghiệp vụ

- Thiếu stock là kết quả nghiệp vụ. Product ghi `STOCK_REJECTED`; command add được
  xem là đã xử lý và bị xóa khỏi queue, không retry vô hạn.
- Exception hạ tầng hoặc message không hợp lệ không bị consumer xóa. SQS retry và
  chuyển message sang DLQ sau năm lần nhận.
- Optimistic locking conflict tại Cart API trả `409 CART_008` để client retry.
- `GET product` trước khi add không bảo đảm stock; nó chỉ giúp trả lỗi sớm trong
  trường hợp snapshot đã thiếu. Atomic update tại Product mới là quyết định cuối.

## 10. Dữ liệu legacy

Cart item được tạo trước reservation saga không có `reservationId`, vì vậy không
thể release idempotently. Remove một item như vậy trả `409 CART_009` với code
`CART_MIGRATION_REQUIRED`.

Khi nâng cấp môi trường đang có dữ liệu, chọn một trong hai cách:

1. Xóa cart cũ nếu đây là môi trường development/test.
2. Viết migration đối chiếu cart quantity với stock reservation lịch sử trước khi
   cho phép remove.

Không được tự tạo một release event chỉ từ `productId + quantity`, vì Product không
thể biết quantity đó đã từng được trừ hay chưa.

## 11. Kiểm tra LocalStack

Liệt kê queue:

```powershell
docker exec mini-product-localstack awslocal sqs list-queues --region ap-southeast-1
```

Kiểm tra redrive policy:

```powershell
docker exec mini-product-localstack awslocal sqs get-queue-attributes `
  --queue-url http://sqs.ap-southeast-1.localhost.localstack.cloud:4566/000000000000/cart-add-events `
  --attribute-names RedrivePolicy `
  --region ap-southeast-1
```
