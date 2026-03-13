# Lazer Order — Tài liệu API đầy đủ

> **Mục đích:** Tài liệu đầy đủ cho Frontend để kết nối toàn bộ API của hệ thống Lazer Order.
>
> **Base URL:** `http://localhost:8080`
> **Swagger UI:** `http://localhost:8080/swagger-ui/index.html`

---

## Mục lục

1. [Authentication & JWT](#1-authentication--jwt)
2. [Cấu trúc Response chung](#2-cấu-trúc-response-chung)
3. [Tổng quan luồng hoạt động](#3-tổng-quan-luồng-hoạt-động)
4. [Material — Vật liệu](#4-material--vật-liệu)
5. [LaserMachine — Máy laser](#5-lasermachine--máy-laser)
6. [Print Pricing — Bảng giá in](#6-print-pricing--bảng-giá-in)
7. [Image — Ảnh](#7-image--ảnh)
8. [Vector Image — Xử lý ảnh AI](#8-vector-image--xử-lý-ảnh-ai)
9. [Order — Đơn hàng](#9-order--đơn-hàng)
10. [Engraving Parameter — Thông số khắc](#10-engraving-parameter--thông-số-khắc)
11. [Payment — Thanh toán](#11-payment--thanh-toán)
12. [User — Ví & Giao dịch](#12-user--ví--giao-dịch)
13. [Admin — Quản trị](#13-admin--quản-trị)
14. [Mapping Power → GRBL S-value](#14-mapping-power--grbl-s-value)
15. [Mô hình dữ liệu tóm tắt](#15-mô-hình-dữ-liệu-tóm-tắt)

---

## 1. Authentication & JWT

### Đăng ký tài khoản mới

**`POST /api/v1/auth/register`** — Public (không cần token)

**Request body:**

```json
{
  "email": "user@example.com",
  "password": "password123"
}
```

| Field | Required | Validation |
|-------|----------|-----------|
| `email` | ✅ | Đúng định dạng email |
| `password` | ✅ | Tối thiểu 6 ký tự |

**Response `data`:**

```json
{
  "userId": 1,
  "token": "eyJhbGciOiJIUzUxMiJ9...",
  "role": "USER"
}
```

> **Lưu ý:** Đăng ký luôn tạo tài khoản với role `USER`. Role `ADMIN` được gán thủ công bởi hệ thống.

---

### Đăng nhập

**`POST /api/v1/auth/login`** — Public (không cần token)

**Request body:**

```json
{
  "email": "admin@example.com",
  "password": "password123"
}
```

**Response `data`:**

```json
{
  "userId": 7,
  "token": "eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJhZG1pbjFAZW1haWwuY29tIiwiaWF0IjoxNzczMjAzNTUxLCJleHAiOjE3NzMyODk5NTF9...",
  "role": "ADMIN"
}
```

`role` có thể là `"USER"` hoặc `"ADMIN"`.

---

### Sử dụng Token

Sau khi đăng nhập, đính kèm token vào **mọi request** yêu cầu xác thực:

```
Authorization: Bearer <token>
```

**Ví dụ với fetch:**

```js
const response = await fetch('/api/v1/orders', {
  headers: {
    'Authorization': `Bearer ${localStorage.getItem('token')}`,
    'Content-Type': 'application/json'
  }
});
```

> Token có thời hạn **24 giờ**. Khi hết hạn, response trả về `401 Unauthorized` — FE cần redirect về trang login.

---

## 2. Cấu trúc Response chung

Tất cả API đều bọc kết quả trong wrapper:

```json
{
  "success": true,
  "message": "string",
  "data": { ... }
}
```

Khi lỗi:

```json
{
  "success": false,
  "message": "Mô tả lỗi cụ thể",
  "data": null
}
```

### Bảng HTTP Status Code

| Code | Ý nghĩa | Khi nào |
|------|---------|---------|
| `200` | OK | GET, PUT, PATCH thành công |
| `201` | Created | POST tạo mới thành công |
| `204` | No Content | DELETE thành công (không có body) |
| `400` | Bad Request | Dữ liệu đầu vào không hợp lệ |
| `401` | Unauthorized | Thiếu token hoặc token sai/hết hạn |
| `403` | Forbidden | Token hợp lệ nhưng không đủ quyền |
| `404` | Not Found | Resource không tồn tại |
| `413` | Payload Too Large | File upload vượt quá 10MB |
| `422` | Unprocessable Entity | Logic lỗi (vd: số dư không đủ) |
| `500` | Internal Server Error | Lỗi phía server |

---

## 3. Tổng quan luồng hoạt động

```
┌─────────────────────────────────────────────────────────────────┐
│ ADMIN SETUP (một lần)                                           │
│                                                                 │
│  POST /api/v1/laser-machines   → Tạo máy laser                 │
│  POST /api/v1/materials        → Tạo vật liệu (kèm template)   │
│  POST /api/v1/print-pricing    → Tạo bảng giá                  │
└─────────────────────────────────────────────────────────────────┘
          ↓
┌─────────────────────────────────────────────────────────────────┐
│ USER/GUEST ĐẶT HÀNG                                            │
│                                                                 │
│  1. GET  /api/v1/print-pricing  → Xem bảng giá, chọn gói       │
│  2. POST /api/v1/images/upload  → Upload ảnh → nhận imageId    │
│  3. POST /api/v1/orders         → Tạo đơn (printPricingId +    │
│                                   imageId)                      │
│     Server tự động tạo EngravingParameter từ Material template │
└─────────────────────────────────────────────────────────────────┘
          ↓
┌─────────────────────────────────────────────────────────────────┐
│ ADMIN DUYỆT ĐƠN                                                │
│                                                                 │
│  1. GET   /api/v1/orders              → Xem danh sách đơn      │
│  2. GET   /api/v1/orders/{id}         → Xem chi tiết + params  │
│  3. PATCH /api/v1/orders/{id}/                                  │
│           engraving-parameters        → Chỉnh thông số (nếu cần)│
│  4a. PUT  /api/v1/orders/{id}/approve → Duyệt → gen G-code     │
│  4b. PUT  /api/v1/orders/{id}/reject  → Từ chối kèm lý do      │
└─────────────────────────────────────────────────────────────────┘
```

---

## 4. Material — Vật liệu

### `GET /api/v1/materials` — Danh sách vật liệu

**Auth:** Required (any role)

**Query params:**

| Param | Type | Default | Mô tả |
|-------|------|---------|-------|
| `page` | integer | `0` | Số trang (0-indexed) |
| `size` | integer | `20` | Số item mỗi trang |
| `sort` | string | `id,desc` | Ví dụ: `name,asc` |

**Response `data`:**

```json
{
  "totalElements": 3,
  "totalPages": 1,
  "size": 20,
  "content": [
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
  ],
  "number": 0,
  "first": true,
  "last": true,
  "numberOfElements": 3,
  "empty": false
}
```

> Các field `default*` có thể là `null` nếu vật liệu không có template thông số khắc.

---

### `POST /api/v1/materials` — Tạo vật liệu _(Admin only)_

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

| Field | Required | Validation | Mô tả |
|-------|----------|-----------|-------|
| `name` | ✅ | NotBlank | Tên vật liệu |
| `pricePerUnit` | ✅ | ≥ 0 | Giá mỗi đơn vị |
| `color` | ❌ | | Màu sắc |
| `description` | ❌ | | Mô tả |
| `defaultPower` | ❌ | | Công suất mặc định (%). Nếu null → đơn hàng sẽ không có EngravingParameter auto-generated |
| `defaultSpeed` | ❌ | | Tốc độ mặc định (mm/min) |
| `defaultDpi` | ❌ | | DPI mặc định |
| `defaultPasses` | ❌ | | Số lần chạy mặc định |
| `defaultMode` | ❌ | `RASTER`/`VECTOR` | Chế độ khắc mặc định |

**Response `data`:** MaterialResponse (schema như GET content item trên)

**HTTP Status:** `201 Created`

---

### `PUT /api/v1/materials/{id}` — Cập nhật vật liệu _(Admin only)_

**Path param:** `id` (Long)

**Request body** (tất cả field đều optional):

```json
{
  "name": "Wood 3mm v2",
  "color": "light-brown",
  "description": "Gỗ thông 3mm loại mới",
  "pricePerUnit": 55000,
  "defaultPower": 85,
  "defaultSpeed": 2800,
  "defaultDpi": 254,
  "defaultPasses": 2,
  "defaultMode": "RASTER"
}
```

**Response `data`:** MaterialResponse đã cập nhật. **HTTP Status:** `200`

---

### `DELETE /api/v1/materials/{id}` — Xóa vật liệu _(Admin only)_

**Path param:** `id` (Long)

**Response:** `204 No Content` (không có body)

---

## 5. LaserMachine — Máy laser

### `GET /api/v1/laser-machines` — Danh sách máy laser

**Auth:** Required (any role)

**Response `data`** (array):

```json
[
  {
    "id": 1,
    "name": "Laser CO2 60W",
    "macAddress": "AA:BB:CC:DD:EE:FF",
    "description": "Máy laser chính xưởng A",
    "status": "AVAILABLE"
  }
]
```

| Giá trị `status` | Ý nghĩa |
|-----------------|---------|
| `AVAILABLE` | Máy sẵn sàng nhận lệnh |
| `BUSY` | Đang thực hiện đơn hàng |
| `MAINTENANCE` | Đang bảo trì |
| `OFFLINE` | Mất kết nối |

---

### `GET /api/v1/laser-machines/{id}` — Chi tiết máy laser

**Path param:** `id` (Long)

**Response `data`:** LaserMachineResponse

---

### `POST /api/v1/laser-machines` — Tạo máy laser _(Admin only)_

**Request body:**

```json
{
  "name": "Laser CO2 60W",
  "macAddress": "AA:BB:CC:DD:EE:FF",
  "description": "Máy laser chính xưởng A"
}
```

`name` bắt buộc. `macAddress` và `description` tùy chọn.

**HTTP Status:** `201 Created`

---

### `PUT /api/v1/laser-machines/{id}` — Cập nhật máy laser _(Admin only)_

**Request body:**

```json
{
  "name": "Laser CO2 60W Updated",
  "macAddress": "AA:BB:CC:DD:EE:FF",
  "description": "Mô tả mới"
}
```

Tất cả field tùy chọn.

---

### `PATCH /api/v1/laser-machines/{id}/status` — Cập nhật trạng thái máy _(Admin only)_

Dùng để chuyển trạng thái thủ công (vd: đưa máy vào bảo trì).

**Request body:**

```json
{
  "status": "MAINTENANCE"
}
```

**Response `data`:** LaserMachineResponse đã cập nhật.

---

### `DELETE /api/v1/laser-machines/{id}` — Xóa máy laser _(Admin only)_

**Response:** `204 No Content`

---

## 6. Print Pricing — Bảng giá in

> Mỗi PrintPricing = tổ hợp `Material + LaserMachine + Kích thước → Giá`.
> FE gọi `GET /api/v1/print-pricing` để hiển thị cho user chọn gói khi đặt hàng.

### `GET /api/v1/print-pricing` — Toàn bộ bảng giá

**Auth:** Required (any role)

**Response `data`** (array):

```json
[
  {
    "id": 1,
    "material": {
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
    },
    "laserMachine": {
      "id": 1,
      "name": "Laser CO2 60W",
      "macAddress": "AA:BB:CC:DD:EE:FF",
      "description": "Máy laser chính xưởng A",
      "status": "AVAILABLE"
    },
    "size": "100x60",
    "basePrice": 150000
  }
]
```

> **FE note:** Dùng `id` của PrintPricing (field `printPricingId`) khi tạo Order.

---

### `POST /api/v1/print-pricing` — Tạo bảng giá _(Admin only)_

**Request body:**

```json
{
  "materialId": 1,
  "laserMachineId": 1,
  "size": "100x60",
  "basePrice": 150000
}
```

Tất cả field đều **bắt buộc**.

**Response `data`:** PrintPricingResponse. **HTTP Status:** `201 Created`

---

### `PUT /api/v1/print-pricing/{id}` — Cập nhật bảng giá _(Admin only)_

**Path param:** `id` (Long)

**Request body** (tất cả field bắt buộc):

```json
{
  "materialId": 1,
  "laserMachineId": 2,
  "size": "120x80",
  "basePrice": 200000
}
```

**Response `data`:** PrintPricingResponse đã cập nhật.

---

### `DELETE /api/v1/print-pricing/{id}` — Xóa bảng giá _(Admin only)_

**Path param:** `id` (Long)

**Response:** `204 No Content`

---

## 7. Image — Ảnh

> FE phải **upload ảnh trước** khi tạo Order để nhận `imageId`.

### `POST /api/v1/images/upload` — Upload file ảnh ⭐

**Auth:** Required

**Content-Type:** `multipart/form-data`

**Query params:**

| Param | Required | Mô tả |
|-------|----------|-------|
| `userId` | ✅ | ID của user sở hữu ảnh |
| `imageType` | ❌ | Loại ảnh, vd: `"original"`, `"processed"` |

**Form data:** `file` — file ảnh (jpg, png, gif, webp — tối đa **10MB**)

**Response `data`:**

```json
{
  "id": 17,
  "userId": 5,
  "filePath": "https://pub-xxx.r2.dev/images/uuid.png",
  "imageType": "original",
  "createdAt": "2026-03-11T10:00:00"
}
```

> **FE note:** Lưu `id` làm `imageId` cho bước tạo Order.

---

### `POST /api/v1/images` — Tạo metadata ảnh (không upload)

Dùng khi ảnh đã có URL sẵn.

**Request body:**

```json
{
  "userId": 5,
  "filePath": "https://cdn.example.com/my-image.png",
  "imageType": "original"
}
```

`userId` và `filePath` bắt buộc. **HTTP Status:** `201 Created`

---

### `GET /api/v1/images/user/{userId}` — Ảnh theo user

**Path param:** `userId` (Long)

**Response `data`:** `ImageResponse[]`

```json
[
  {
    "id": 17,
    "userId": 5,
    "filePath": "https://pub-xxx.r2.dev/images/uuid.png",
    "imageType": "original",
    "createdAt": "2026-03-11T10:00:00"
  }
]
```

---

## 8. Vector Image — Xử lý ảnh AI

### `POST /api/v1/vector-images/process` — Xử lý ảnh bằng Gemini AI

Upload ảnh, AI xử lý theo prompt rồi lưu kết quả.

**Auth:** Required

**Content-Type:** `multipart/form-data`

**Query params:**

| Param | Required | Mô tả |
|-------|----------|-------|
| `userId` | ✅ | ID user sở hữu ảnh |
| `prompt` | ❌ | Mô tả cách AI xử lý, vd: `"Convert to vector line art"` |

**Form data:** `file` — file ảnh (jpg, png, gif, webp — tối đa **10MB**)

**Response `data`:**

```json
{
  "imageId": 18,
  "originalFileName": "design.png",
  "processedFilePath": "https://pub-xxx.r2.dev/images/ai_uuid.png",
  "publicUrl": "https://pub-xxx.r2.dev/images/ai_uuid.png",
  "imageType": "ai_processed",
  "userId": 5,
  "aiDescription": "Converted to clean vector line art",
  "createdAt": "2026-03-11T10:05:00"
}
```

**HTTP Status:** `201 Created`

---

## 9. Order — Đơn hàng

### Schema `OrderResponse`

Tất cả endpoint Order trả về hoặc chứa `OrderResponse`:

```json
{
  "id": 42,
  "user": {
    "id": 5,
    "email": "user@example.com",
    "balance": 500000,
    "role": "USER",
    "createdAt": "2026-01-01T00:00:00"
  },
  "guestName": null,
  "guestPhone": null,
  "shippingAddress": "123 Đường ABC, Hà Nội",
  "size": "100x60",
  "imagePath": "https://pub-xxx.r2.dev/images/uuid.png",
  "status": "PENDING",
  "totalAmount": 150000,
  "rejectionReason": null,
  "gcodeUrl": null,
  "createdAt": "2026-03-11T10:10:00",
  "engravingParameter": {
    "power": 80,
    "speed": 3000,
    "dpi": 254,
    "passes": 2,
    "mode": "RASTER"
  }
}
```

| Field | Nullable | Mô tả |
|-------|----------|-------|
| `user` | ✅ | `null` nếu là khách vãng lai |
| `guestName` | ✅ | Tên khách vãng lai |
| `guestPhone` | ✅ | SĐT khách vãng lai |
| `engravingParameter` | ✅ | `null` nếu material không có template và admin chưa set |
| `rejectionReason` | ✅ | Lý do từ chối (chỉ có khi `status = REJECTED`) |
| `gcodeUrl` | ✅ | URL file G-code (chỉ có sau khi approve) |

| Giá trị `status` | Ý nghĩa |
|-----------------|---------|
| `PENDING` | Đang chờ admin duyệt |
| `APPROVED` | Đã duyệt, G-code đã được gen |
| `REJECTED` | Bị từ chối |

---

### `POST /api/v1/orders` — Tạo đơn hàng

**Auth:** Không bắt buộc (khách vãng lai không cần token)

**Request body:**

```json
{
  "userId": 5,
  "customerName": "Nguyễn Văn A",
  "customerPhone": "0901234567",
  "shippingAddress": "123 Đường ABC, Hà Nội",
  "printPricingId": 1,
  "imageId": 17
}
```

| Field | Required | Mô tả |
|-------|----------|-------|
| `printPricingId` | ✅ | ID PrintPricing — xác định vật liệu, máy, kích thước, giá |
| `imageId` | ✅ | ID ảnh cần khắc (phải upload trước) |
| `userId` | ❌ | `null` hoặc bỏ qua nếu là khách vãng lai |
| `customerName` | ❌ | Tên người đặt |
| `customerPhone` | ❌ | SĐT người đặt |
| `shippingAddress` | ❌ | Địa chỉ giao hàng |

> **Server tự động** tạo `EngravingParameter` từ template của Material (dựa theo PrintPricing). FE **không** gửi thông số khắc.

**Response `data`:** `OrderResponse` với `status: "PENDING"` **HTTP Status:** `201 Created`

---

### `GET /api/v1/orders` — Danh sách đơn hàng _(Admin only)_

**Query params:**

| Param | Type | Default |
|-------|------|---------|
| `page` | integer | `0` |
| `size` | integer | `20` |
| `sort` | string | `id,desc` |

**Response `data`:** Paginated `OrderResponse[]` (cấu trúc tương tự Material GET)

---

### `GET /api/v1/orders/{id}` — Chi tiết đơn hàng _(Admin only)_

**Path param:** `id` (Long)

**Response `data`:** `OrderResponse` đầy đủ

---

### `GET /api/v1/orders/user/{userId}` — Đơn hàng theo user

**Auth:** Admin **hoặc** chính user đó (owner check)

**Path param:** `userId` (Long)

**Response `data`:** `OrderResponse[]`

---

### `GET /api/v1/orders/phone/{phone}` — Đơn hàng theo SĐT _(Admin only)_

**Path param:** `phone` (String)

**Response `data`:** `OrderResponse[]`

---

### `PUT /api/v1/orders/{id}/approve` — Duyệt đơn hàng _(Admin only)_

**Path param:** `id` (Long)

Không có request body.

Server tự động:
1. Đổi `status` → `APPROVED`
2. Gen G-code từ `engravingParameter` hiện tại (`feedrate = speed`, `S = power × 10`)
3. Upload G-code lên storage → điền `gcodeUrl`

**Response `data`:** `OrderResponse` với `status: "APPROVED"` và `gcodeUrl` đã có giá trị.

---

### `PUT /api/v1/orders/{id}/reject` — Từ chối đơn hàng _(Admin only)_

**Path param:** `id` (Long)

**Request body:**

```json
{
  "reason": "Ảnh không đủ chất lượng để khắc laser"
}
```

`reason` **bắt buộc**, không được rỗng.

**Response `data`:** `OrderResponse` với `status: "REJECTED"` và `rejectionReason` đã có giá trị.

---

## 10. Engraving Parameter — Thông số khắc

### `PATCH /api/v1/orders/{id}/engraving-parameters` — Override thông số khắc _(Admin only)_

Admin chỉnh sửa thông số khắc trước khi approve để gen G-code chính xác.

> ⚠️ **Chỉ hoạt động khi `status = PENDING`.** Đơn đã `APPROVED` hoặc `REJECTED` sẽ báo lỗi.
>
> Nếu đơn chưa có `engravingParameter` (Material không có template), endpoint này sẽ **tạo mới** thay vì cập nhật.

**Path param:** `id` (Long)

**Request body** (tất cả field **bắt buộc**):

```json
{
  "power": 90,
  "speed": 2500,
  "dpi": 300,
  "passes": 3,
  "mode": "VECTOR"
}
```

| Field | Type | Validation | Mô tả |
|-------|------|-----------|-------|
| `power` | `integer` | 1–100 | Công suất laser (%) |
| `speed` | `integer` | ≥ 1 | Tốc độ đầu khắc (mm/min) |
| `dpi` | `integer` | ≥ 1 | Độ phân giải |
| `passes` | `integer` | ≥ 1 | Số lần chạy lại trên cùng đường |
| `mode` | `string` | `"RASTER"` hoặc `"VECTOR"` | Chế độ khắc |

**Response `data`:** `OrderResponse` đầy đủ với `engravingParameter` đã cập nhật.

---

### Luồng admin điển hình

```
1. GET  /api/v1/orders                           → Xem danh sách đơn PENDING
2. GET  /api/v1/orders/{id}                      → Xem chi tiết + engravingParameter
3. PATCH /api/v1/orders/{id}/engraving-parameters → Chỉnh thông số (nếu cần)
4a. PUT  /api/v1/orders/{id}/approve             → Duyệt → server gen G-code
4b. PUT  /api/v1/orders/{id}/reject              → Từ chối kèm lý do
```

---

## 11. Payment — Thanh toán

### `POST /api/v1/payments` — Tạo thanh toán

**Auth:** Required

**Request body:**

```json
{
  "orderId": 42,
  "paymentMethodId": 1,
  "amount": 150000
}
```

Tất cả field đều **bắt buộc**. `amount` phải ≥ 0.

**Response `data`:**

```json
{
  "id": 10,
  "orderId": 42,
  "paymentMethodName": "Bank Transfer",
  "amount": 150000,
  "status": "COMPLETED",
  "createdAt": "2026-03-11T10:15:00"
}
```

**HTTP Status:** `201 Created`

---

### `GET /api/v1/payments/order/{orderId}` — Lịch sử thanh toán theo đơn

**Auth:** Required

**Path param:** `orderId` (Long)

**Response `data`:** `PaymentResponse[]`

---

## 12. User — Ví & Giao dịch

> Base path: `/api/user` (khác với `/api/v1/`).
> Tất cả endpoint yêu cầu role **USER** và dùng thông tin từ JWT token (không cần truyền userId).

---

### `GET /api/user/balance` — Xem số dư ví

**Response `data`:**

```json
{
  "balance": 500000,
  "email": "user@example.com"
}
```

---

### `POST /api/user/topup` — Nạp tiền vào ví

**Request body:**

```json
{
  "amount": 200000,
  "description": "Nạp tiền qua MOMO"
}
```

`amount` bắt buộc (> 0). `description` tùy chọn.

**Response `data`:**

```json
{
  "id": 5,
  "type": "TOPUP",
  "amount": 200000,
  "balanceBefore": 300000,
  "balanceAfter": 500000,
  "description": "Nạp tiền qua MOMO",
  "createdAt": "2026-03-11T10:20:00"
}
```

---

### `POST /api/user/pay` — Thanh toán từ ví

**Request body:**

```json
{
  "amount": 150000,
  "description": "Thanh toán đơn #42"
}
```

`amount` bắt buộc. Trả lỗi `422` nếu số dư không đủ.

**Response `data`:** TransactionResponse (tương tự topup với `type: "PAYMENT"`)

---

### `GET /api/user/transactions` — Lịch sử giao dịch

**Response `data`:** `TransactionResponse[]` (mảng, mới nhất lên đầu)

```json
[
  {
    "id": 5,
    "type": "TOPUP",
    "amount": 200000,
    "balanceBefore": 300000,
    "balanceAfter": 500000,
    "description": "Nạp tiền qua MOMO",
    "createdAt": "2026-03-11T10:20:00"
  }
]
```

| Giá trị `type` | Ý nghĩa |
|---------------|---------|
| `TOPUP` | Nạp tiền |
| `PAYMENT` | Thanh toán |
| `DEPOSIT` | Được ghi trong schema (alias của TOPUP) |

---

### `GET /api/user/profile` — Xem thông tin cá nhân

**Response `data`:** String (placeholder — chưa implement đầy đủ)

---

### `GET /api/user/orders` — Đơn hàng của mình

**Response `data`:** String (placeholder — dùng `GET /api/v1/orders/user/{userId}` thay thế)

---

## 13. Admin — Quản trị

> Base path: `/api/v1/admin`. Tất cả yêu cầu role **ADMIN**.

---

### `GET /api/v1/admin/dashboard` — Dashboard chào mừng

**Response `data`:** `"Admin Dashboard - Welcome admin@example.com"` (String)

---

### `GET /api/v1/admin/dashboard/stats` — Thống kê tổng quan

**Response `data`:**

```json
{
  "totalRevenue": 15000000,
  "totalOrders": 120,
  "totalUsers": 85,
  "conversionRate": 0.72,
  "revenueByMonth": [
    { "month": "2026-01", "revenue": 4500000, "orders": 35 },
    { "month": "2026-02", "revenue": 5200000, "orders": 42 }
  ],
  "userGrowth": [
    { "month": "2026-01", "users": 30 },
    { "month": "2026-02", "users": 28 }
  ],
  "ordersByStatus": [
    { "status": "PENDING", "count": 12 },
    { "status": "APPROVED", "count": 95 },
    { "status": "REJECTED", "count": 13 }
  ],
  "topProducts": [
    { "name": "Wood 3mm / 100x60", "orders": 45, "revenue": 6750000 }
  ]
}
```

---

### `GET /api/v1/admin/users` — Danh sách users

**Response `data`:** String (placeholder — chưa implement đầy đủ)

---

## 14. Mapping Power → GRBL S-value

Server tự tính khi gen G-code. FE chỉ cần hiển thị `power` dưới dạng phần trăm.

```
S-value = power (%) × 10

Ví dụ:
  power = 80   →  M4 S800   (feedrate = speed mm/min)
  power = 50   →  M4 S500
  power = 100  →  M4 S1000
```

---

## 15. Mô hình dữ liệu tóm tắt

```
LaserMachine
 └─ id, name, macAddress, description
 └─ status: AVAILABLE | BUSY | MAINTENANCE | OFFLINE

Material
 ├─ id, name, color, description, pricePerUnit
 └─ defaultPower*, defaultSpeed*, defaultDpi*, defaultPasses*, defaultMode*

PrintPricing
 ├─ id, size, basePrice
 ├─ material    → Material
 └─ laserMachine → LaserMachine

Image
 └─ id, userId, filePath (URL R2), imageType, createdAt

Order
 ├─ id, status, size, totalAmount, shippingAddress, createdAt
 ├─ user*           → User (null nếu khách vãng lai)
 ├─ guestName*, guestPhone*
 ├─ imagePath       (URL ảnh gốc)
 ├─ rejectionReason* (chỉ có khi REJECTED)
 ├─ gcodeUrl*        (chỉ có sau APPROVE)
 └─ engravingParameter* → EngravingParameter

EngravingParameter  (quan hệ 1-1 với Order)
 └─ power (1-100), speed (≥1), dpi (≥1), passes (≥1), mode (RASTER|VECTOR)

Payment
 └─ id, orderId, paymentMethodName, amount, status, createdAt

Transaction
 └─ id, type (TOPUP|PAYMENT), amount, balanceBefore, balanceAfter, description, createdAt
```

`*` = nullable / optional

---

## Bảng tổng hợp tất cả API

| Method | Endpoint | Auth | Mô tả |
|--------|----------|------|-------|
| POST | `/api/v1/auth/register` | Public | Đăng ký |
| POST | `/api/v1/auth/login` | Public | Đăng nhập |
| GET | `/api/v1/materials` | Any | Danh sách vật liệu (paginated) |
| POST | `/api/v1/materials` | Admin | Tạo vật liệu |
| PUT | `/api/v1/materials/{id}` | Admin | Cập nhật vật liệu |
| DELETE | `/api/v1/materials/{id}` | Admin | Xóa vật liệu |
| GET | `/api/v1/laser-machines` | Any | Danh sách máy laser |
| GET | `/api/v1/laser-machines/{id}` | Any | Chi tiết máy laser |
| POST | `/api/v1/laser-machines` | Admin | Tạo máy laser |
| PUT | `/api/v1/laser-machines/{id}` | Admin | Cập nhật máy laser |
| PATCH | `/api/v1/laser-machines/{id}/status` | Admin | Cập nhật trạng thái máy |
| DELETE | `/api/v1/laser-machines/{id}` | Admin | Xóa máy laser |
| GET | `/api/v1/print-pricing` | Any | Toàn bộ bảng giá |
| POST | `/api/v1/print-pricing` | Admin | Tạo bảng giá |
| PUT | `/api/v1/print-pricing/{id}` | Admin | Cập nhật bảng giá |
| DELETE | `/api/v1/print-pricing/{id}` | Admin | Xóa bảng giá |
| POST | `/api/v1/images` | Any | Tạo metadata ảnh |
| POST | `/api/v1/images/upload` | Any | Upload file ảnh ⭐ |
| GET | `/api/v1/images/user/{userId}` | Any | Ảnh theo user |
| POST | `/api/v1/vector-images/process` | Any | Xử lý ảnh AI |
| POST | `/api/v1/orders` | Public | Tạo đơn hàng |
| GET | `/api/v1/orders` | Admin | Danh sách đơn (paginated) |
| GET | `/api/v1/orders/{id}` | Admin | Chi tiết đơn |
| GET | `/api/v1/orders/user/{userId}` | Admin/Owner | Đơn theo user |
| GET | `/api/v1/orders/phone/{phone}` | Admin | Đơn theo SĐT |
| PUT | `/api/v1/orders/{id}/approve` | Admin | Duyệt đơn → gen G-code |
| PUT | `/api/v1/orders/{id}/reject` | Admin | Từ chối đơn |
| PATCH | `/api/v1/orders/{id}/engraving-parameters` | Admin | Override thông số khắc |
| POST | `/api/v1/payments` | Any | Tạo thanh toán |
| GET | `/api/v1/payments/order/{orderId}` | Any | Thanh toán theo đơn |
| GET | `/api/user/balance` | User | Xem số dư ví |
| POST | `/api/user/topup` | User | Nạp tiền ví |
| POST | `/api/user/pay` | User | Thanh toán từ ví |
| GET | `/api/user/transactions` | User | Lịch sử giao dịch |
| GET | `/api/user/profile` | User | Thông tin cá nhân |
| GET | `/api/v1/admin/dashboard` | Admin | Dashboard |
| GET | `/api/v1/admin/dashboard/stats` | Admin | Thống kê tổng quan |
| GET | `/api/v1/admin/users` | Admin | Danh sách users |

