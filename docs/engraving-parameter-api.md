# Engraving Parameter — API Documentation

> **Mục đích:** Tài liệu này mô tả đầy đủ luồng, API và cấu trúc dữ liệu liên quan đến thông số khắc laser (`EngravingParameter`) để FE triển khai.

---

## Tổng quan luồng

```
[Admin tạo Material]                 [FE hiển thị gợi ý]
  └─ POST /materials                   └─ GET /materials → xem defaultPower/Speed/DPI...
          ↓
[Admin tạo PrintPricing]
  └─ POST /print-pricing (gán material_id)
          ↓
[User/Guest đặt hàng]
  └─ POST /orders
          ↓ (auto)
  Server copy template từ Material → tạo EngravingParameter cho Order
          ↓
[Admin xem thông số khắc trong Order]
  └─ GET /orders/{id}  →  response có trường engravingParameter
          ↓ (nếu cần chỉnh)
[Admin override thông số]
  └─ PATCH /orders/{id}/engraving-parameters
          ↓
[Server gen G-code dùng thông số thực tế]
  └─ AUTO khi approveOrder → feedrate=speed, S=power×10
```

---

## 1. Material — Xem thông số mẫu

### `GET /api/v1/materials`

Trả về danh sách vật liệu, **bao gồm thông số khắc template**.

**Response `data.content[]`:**

```json
{
  "id": 1,
  "name": "Wood 3mm",
  "color": "brown",
  "description": "Gỗ thông 3mm",
  "pricePerUnit": 50000,

  "defaultPower": 80,
  "defaultSpeed": 3000,
  "defaultDpi": 254,
  "defaultPasses": 2,
  "defaultMode": "RASTER"
}
```

> **FE note:** Dùng các field `default*` để hiển thị cho người dùng biết mức thông số tiêu biểu của từng vật liệu (preview trước khi đặt hàng).

---

### `POST /api/v1/materials` _(Admin only)_

Tạo vật liệu mới **có thể kèm template thông số khắc**.

**Request body:**

```json
{
  "name": "Acrylic 5mm",
  "color": "transparent",
  "description": "Mica trong suốt 5mm",
  "pricePerUnit": 80000,

  "defaultPower": 90,
  "defaultSpeed": 2000,
  "defaultDpi": 300,
  "defaultPasses": 3,
  "defaultMode": "VECTOR"
}
```

> Các field `default*` đều **optional** — nếu không điền, vật liệu sẽ không có template, server sẽ dùng fallback khi gen G-code.

---

### `PUT /api/v1/materials/{id}` _(Admin only)_

Cập nhật vật liệu. Có thể cập nhật/xóa template bằng cách truyền `null`.

**Request body:**

```json
{
  "defaultPower": 85,
  "defaultSpeed": 2500
}
```

---

## 2. Order — Xem thông số khắc thực tế

### `GET /api/v1/orders/{id}`

Trả về chi tiết đơn hàng, **bao gồm thông số khắc đang được áp dụng**.

**Response `data`:**

```json
{
  "id": 42,
  "status": "PENDING",
  "size": "100x60",
  "totalAmount": 150000,
  "createdAt": "2026-03-06T13:30:00",

  "engravingParameter": {
    "power": 80,
    "speed": 3000,
    "dpi": 254,
    "passes": 2,
    "mode": "RASTER"
  },

  "user": { ... },
  "imagePath": "https://cdn.example.com/...",
  "rejectionReason": null,
  "gcodeUrl": null
}
```

> **FE note:** `engravingParameter` có thể là `null` nếu Material không có template và admin chưa set thủ công.

---

### `POST /api/v1/orders`

Tạo đơn hàng. Server **tự động tạo `EngravingParameter`** từ template của Material được chọn qua `printPricingId`.

**Request body:**

```json
{
  "userId": 5,
  "customerName": "Nguyễn Văn A",
  "customerPhone": "0901234567",
  "shippingAddress": "123 Đường ABC, Hà Nội",
  "printPricingId": 3,
  "imageId": 17
}
```

> FE **không cần gửi thông số khắc** khi tạo Order — server tự lấy từ Material template.

---

## 3. Admin override thông số khắc

### `PATCH /api/v1/orders/{id}/engraving-parameters` _(Admin only)_

Admin chỉnh sửa thông số khắc của một đơn hàng cụ thể, **trước khi approve** để gen G-code chính xác.

**Request body** (tất cả field đều bắt buộc):

```json
{
  "power": 90,
  "speed": 2500,
  "dpi": 300,
  "passes": 3,
  "mode": "VECTOR"
}
```

| Field    | Type      | Range                      | Mô tả                    |
| -------- | --------- | -------------------------- | ------------------------ |
| `power`  | `integer` | 1–100                      | Công suất laser (%)      |
| `speed`  | `integer` | ≥ 1                        | Tốc độ đầu khắc (mm/min) |
| `dpi`    | `integer` | ≥ 1                        | Độ phân giải             |
| `passes` | `integer` | ≥ 1                        | Số lần chạy lại          |
| `mode`   | `string`  | `"RASTER"` hoặc `"VECTOR"` | Chế độ khắc              |

**Response:** Trả về `OrderResponse` đầy đủ với `engravingParameter` đã cập nhật.

---

## 4. Luồng admin điển hình

```
1. [GET /api/v1/orders?status=PENDING]   → Xem danh sách đơn chờ duyệt
2. [GET /api/v1/orders/{id}]             → Xem chi tiết, kiểm tra engravingParameter
3. (Nếu cần)
   [PATCH /api/v1/orders/{id}/engraving-parameters]  → Chỉnh thông số
4. [PUT /api/v1/orders/{id}/approve]     → Duyệt đơn → server tự gen G-code với thông số đã set
```

---

## 5. Mapping Power → GRBL S-value

Server tự tính, FE không cần xử lý. Chỉ để tham khảo:

```
S-value = power(%) × 10
Ví dụ: power=80 → M4 S800
        power=50 → M4 S500
```

---

## 6. Mô hình dữ liệu tóm tắt

```
Material
 ├─ id, name, color, description, pricePerUnit
 └─ defaultPower*, defaultSpeed*, defaultDpi*, defaultPasses*, defaultMode*

PrintPricing
 ├─ id, size, basePrice
 ├─ material → Material
 └─ laserMachine → LaserMachine

Order
 ├─ id, status, totalAmount, createdAt, ...
 ├─ printPricing (resolved at creation)
 └─ engravingParameter* → EngravingParameter

EngravingParameter (1-1 với Order)
 └─ power, speed, dpi, passes, mode
```

`*` = nullable / optional
