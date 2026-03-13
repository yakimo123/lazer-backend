# Lazer Order — Activity Diagram tổng quan hệ thống

> **Mục đích:** Mô tả toàn bộ luồng hoạt động chính của hệ thống Lazer Order, từ đăng ký tài khoản đến khi máy laser hoàn thành khắc.
>
> **Cách sử dụng:** Copy khối Mermaid bên dưới → Paste vào draw.io (Extras → Edit Diagram hoặc dùng [mermaid.live](https://mermaid.live)) để render diagram.

---

## Diagram tổng quan

```mermaid
flowchart TD
    %% ============================================================
    %% NGƯỜI DÙNG (USER)
    %% ============================================================
    subgraph USER["👤 Người dùng (User)"]
        direction TB
        A([🚀 Bắt đầu]) --> B{Đã có tài khoản?}
        B -- Chưa --> C[📝 Đăng ký tài khoản<br/><i>POST /auth/register</i>]
        C --> D[🔑 Nhận JWT Token]
        B -- Rồi --> E[🔐 Đăng nhập<br/><i>POST /auth/login</i>]
        E --> D

        D --> F{Cần nạp tiền?}
        F -- Có --> G[💰 Nạp tiền vào ví<br/><i>POST /user/topup</i><br/>WalletService]
        G --> H[📸 Upload ảnh gốc]
        F -- Không --> H

        H[📸 Upload ảnh gốc<br/><i>POST /images/upload</i><br/>→ Cloudflare R2] --> I{Cần AI xử lý ảnh?}

        I -- Có --> J[🤖 AI xử lý ảnh<br/><i>POST /vector-images/process</i><br/>GeminiService → clean ảnh]
        J --> K[📐 Nhận gợi ý kích thước<br/><i>POST /recommendations/size</i><br/>PNG→SVG→Gemini phân tích]
        I -- Không --> K

        K --> L[🛒 Tạo đơn hàng<br/><i>POST /orders</i><br/>Chọn PrintPricing + Image]
        L --> M[📋 Đơn hàng PENDING<br/>Auto tạo EngravingParameter<br/>từ Material template]
    end

    %% ============================================================
    %% ADMIN
    %% ============================================================
    subgraph ADMIN["🛡️ Quản trị viên (Admin)"]
        direction TB
        N[📊 Xem Dashboard<br/><i>GET /admin/dashboard/stats</i>] --> O[📑 Xem danh sách đơn PENDING<br/><i>GET /orders</i>]
        O --> P{Kiểm tra đơn hàng}

        P -- Cần chỉnh thông số --> Q[⚙️ Sửa EngravingParameter<br/><i>PATCH /orders/{id}/engraving-parameters</i><br/>power, speed, dpi, passes, mode]
        Q --> P

        P -- Hợp lệ --> R[✅ Phê duyệt đơn<br/><i>PUT /orders/{id}/approve</i><br/>Status → PROCESSING_IMAGE]

        P -- Không hợp lệ --> S[❌ Từ chối đơn<br/><i>PUT /orders/{id}/reject</i><br/>Status → REJECTED]
        S --> T([🔴 Kết thúc — Đơn bị từ chối])
    end

    %% ============================================================
    %% XỬ LÝ BACKEND (ASYNC PIPELINE)
    %% ============================================================
    subgraph BACKEND["⚙️ Xử lý Backend (Async Pipeline)"]
        direction TB
        U[📡 OrderCreatedEvent<br/>ApplicationEventPublisher] --> V[🔄 OrderProcessingListener<br/>Async Thread Pool]

        V --> W[⬇️ Download ảnh từ R2 URL]
        W --> X[🔀 PNG → SVG<br/><i>vtracer CLI</i><br/>colormode=bw, mode=spline]
        X --> Y[📏 Post-process SVG<br/>Inject kích thước vật lý<br/>SvgPostProcessorService]

        Y --> Z[⚡ SVG → G-code<br/><i>svg2gcode CLI</i><br/>feedrate + S-value từ EngravingParameter]
        Z --> AA[🔢 Round tọa độ G-code<br/>→ 3 chữ số thập phân<br/>Tránh GRBL error]
        AA --> AB[☁️ Upload G-code → R2<br/>R2StorageService]
        AB --> AC[📦 Status → READY_TO_PRINT<br/>Lưu gcodeUrl vào Order]

        AC --> AD{Máy laser<br/>AVAILABLE?}
        AD -- Có --> AE[📨 Gửi MQTT ngay<br/>START_PRINT + gcodeUrl]
        AD -- Không --> AF[⏳ Xếp hàng chờ<br/>Order giữ READY_TO_PRINT]
    end

    %% ============================================================
    %% NHÁNH LỖI PROCESSING
    %% ============================================================
    subgraph ERROR["⚠️ Xử lý lỗi"]
        direction TB
        AG[💥 Lỗi trong pipeline<br/>vtracer/svg2gcode/R2 fail] --> AH[🔴 Status → FAILED_PROCESSING<br/>Log error chi tiết]
    end

    %% ============================================================
    %% MÁY LASER (MQTT IoT)
    %% ============================================================
    subgraph LASER["🔧 Máy Laser (MQTT IoT)"]
        direction TB
        AI[📥 Nhận lệnh MQTT<br/>Topic: lazer/machines/{mac}/command<br/>Command: START_PRINT] --> AJ[⚡ Tải G-code từ URL]
        AJ --> AK[🔥 Bắt đầu khắc laser<br/>Machine status → BUSY<br/>Order status → PRINTING]

        AK --> AL{Khắc xong?}
        AL -- Thành công --> AM[✅ Báo hoàn thành<br/>Machine → AVAILABLE<br/>Order → COMPLETED]
        AL -- Lỗi --> AN[❌ Báo lỗi<br/>Machine → ERROR]

        AM --> AO{Có đơn chờ<br/>READY_TO_PRINT?}
        AO -- Có --> AP[🔄 Dispatch đơn kế tiếp<br/>MachineStatusListener<br/>.dispatchNextOrder]
        AP --> AI
        AO -- Không --> AQ([🟢 Máy rảnh — Chờ đơn mới])
    end

    %% ============================================================
    %% THANH TOÁN
    %% ============================================================
    subgraph PAYMENT["💳 Thanh toán"]
        direction TB
        AR[💵 Tạo thanh toán<br/><i>POST /payments</i><br/>PaymentService] --> AS[📊 Ghi nhận payment<br/>Liên kết Order + PaymentMethod]
        AS --> AT[🧾 Trừ tiền ví<br/><i>POST /user/pay</i><br/>WalletService.pay]
        AT --> AU([💚 Thanh toán hoàn tất])
    end

    %% ============================================================
    %% CONNECTIONS GIỮA CÁC SUBGRAPH
    %% ============================================================
    M --> |Đơn hàng chờ duyệt| O
    R --> |Event publish sau commit| U
    AE --> AI
    AF -.-> |Khi máy AVAILABLE<br/>dispatchNextOrder| AI

    %% Lỗi pipeline
    W -.-> |Exception| AG
    X -.-> |vtracer fail| AG
    Z -.-> |svg2gcode fail| AG
    AB -.-> |R2 upload fail| AG

    %% Thanh toán sau hoàn thành
    AM --> |Đơn hoàn thành| AR

    %% ============================================================
    %% STYLING
    %% ============================================================
    classDef userStyle fill:#E3F2FD,stroke:#1565C0,stroke-width:2px,color:#0D47A1
    classDef adminStyle fill:#FFF3E0,stroke:#E65100,stroke-width:2px,color:#BF360C
    classDef backendStyle fill:#E8F5E9,stroke:#2E7D32,stroke-width:2px,color:#1B5E20
    classDef laserStyle fill:#FCE4EC,stroke:#C62828,stroke-width:2px,color:#B71C1C
    classDef paymentStyle fill:#F3E5F5,stroke:#6A1B9A,stroke-width:2px,color:#4A148C
    classDef errorStyle fill:#FFEBEE,stroke:#D32F2F,stroke-width:2px,color:#B71C1C
    classDef startEnd fill:#FFFFFF,stroke:#333,stroke-width:2px

    class USER userStyle
    class ADMIN adminStyle
    class BACKEND backendStyle
    class LASER laserStyle
    class PAYMENT paymentStyle
    class ERROR errorStyle
```

---

## Giải thích trạng thái đơn hàng (Order Status Flow)

```mermaid
stateDiagram-v2
    [*] --> PENDING : User tạo đơn
    PENDING --> PROCESSING_IMAGE : Admin approve
    PENDING --> REJECTED : Admin reject
    PROCESSING_IMAGE --> READY_TO_PRINT : Pipeline hoàn thành
    PROCESSING_IMAGE --> FAILED_PROCESSING : Pipeline lỗi
    READY_TO_PRINT --> PRINTING : MQTT dispatch to machine
    PRINTING --> COMPLETED : Máy khắc xong
    PRINTING --> FAILED_PROCESSING : Máy báo lỗi
    COMPLETED --> [*]
    REJECTED --> [*]
    FAILED_PROCESSING --> [*]
```

---

## Giải thích trạng thái máy laser (Machine Status Flow)

```mermaid
stateDiagram-v2
    [*] --> AVAILABLE : Khởi tạo / Khắc xong
    AVAILABLE --> BUSY : Nhận lệnh START_PRINT
    BUSY --> AVAILABLE : Khắc hoàn thành
    BUSY --> ERROR : Lỗi phần cứng
    ERROR --> AVAILABLE : Admin reset
    AVAILABLE --> MAINTENANCE : Admin bảo trì
    MAINTENANCE --> AVAILABLE : Admin hoàn tất bảo trì
```

---

## Bảng tổng hợp Actor — Hành động — API

| Actor | Hành động | API Endpoint | Service |
|-------|-----------|-------------|---------|
| User | Đăng ký | `POST /api/v1/auth/register` | AuthService |
| User | Đăng nhập | `POST /api/v1/auth/login` | AuthService |
| User | Nạp tiền ví | `POST /api/user/topup` | WalletService |
| User | Xem số dư | `GET /api/user/balance` | WalletService |
| User | Upload ảnh | `POST /api/v1/images/upload` | ImageService → R2Storage |
| User | AI xử lý ảnh | `POST /api/v1/vector-images/process` | VectorImageService → Gemini |
| User | Gợi ý kích thước | `POST /api/v1/recommendations/size` | OrderRecommendationService |
| User | Tạo đơn hàng | `POST /api/v1/orders` | OrderService |
| User | Xem đơn hàng | `GET /api/v1/orders/user/{id}` | OrderService |
| User | Thanh toán | `POST /api/v1/payments` | PaymentService |
| User | Thanh toán ví | `POST /api/user/pay` | WalletService |
| Admin | Dashboard | `GET /api/v1/admin/dashboard/stats` | AdminService |
| Admin | Xem tất cả đơn | `GET /api/v1/orders` | OrderService |
| Admin | Sửa thông số khắc | `PATCH /api/v1/orders/{id}/engraving-parameters` | OrderService |
| Admin | Phê duyệt đơn | `PUT /api/v1/orders/{id}/approve` | OrderService |
| Admin | Từ chối đơn | `PUT /api/v1/orders/{id}/reject` | OrderService |
| Admin | Quản lý vật liệu | `CRUD /api/v1/materials` | MaterialService |
| Admin | Quản lý máy laser | `CRUD /api/v1/laser-machines` | LaserMachineService |
| Admin | Quản lý bảng giá | `CRUD /api/v1/print-pricing` | PrintPricingService |
| System | Async xử lý ảnh→G-code | Event-driven (internal) | AsyncOrderProcessingService |
| System | MQTT gửi lệnh máy | `lazer/machines/{mac}/command` | MqttService |
| Machine | Báo trạng thái | MQTT inbound → MachineStatusListener | MachineStatusListener |

