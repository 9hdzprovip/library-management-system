# Project Init — Library Management System (Production-Grade Refactor)

> Tài liệu khởi tạo chuẩn hóa kiến trúc, cấu trúc thư mục, tiêu chuẩn kỹ thuật, quy trình Git/PR và định hướng nâng cấp hệ thống từ CRUD cơ bản thành ứng dụng đạt chuẩn production/interview-ready.

---

## 1. Mục tiêu nâng cấp

Biến hệ thống quản lý thư viện hiện tại (`Spring Boot 4 + Java 17 + PostgreSQL + React 19`) từ mức **CRUD 5 bảng** thành một sản phẩm hoàn chỉnh giải quyết các bài toán thực tế:

1. **Security & Auth chuẩn mực**: Chặn privilege escalation khi đăng ký, JWT Access + Refresh Token có cơ chế thu hồi (logout/revoke), cấu hình qua biến môi trường & Spring Profiles, phân quyền chặt chẽ bằng `@PreAuthorize`.
2. **Core Business Workflows (State Machine)**: Luồng mượn online → thủ thư duyệt/từ chối → xuất kho → gia hạn → quá hạn → trả sách / báo mất; hàng đợi đặt giữ chỗ FIFO khi hết sách; hệ thống tính & thu tiền phạt quá hạn; Audit Log và Event-driven Notifications.
3. **Concurrency & Performance**: Chống Race Condition khi nhiều người mượn quyển sách cuối cùng (Pessimistic/Optimistic Locking), xử lý N+1 query (`@EntityGraph`), Pagination/Sorting + Dynamic Search (`JpaSpecificationExecutor`), `@Scheduled` jobs tự động quét quá hạn & nhắc hạn, Redis Cache.
4. **Testing & Observability**: Unit Test (JUnit 5 + Mockito), Integration & Multi-thread Concurrency Test (Testcontainers PostgreSQL + `ExecutorService`), OpenAPI/Swagger UI, Spring Boot Actuator.
5. **UI/UX thiết kế lại từ đầu theo skill `impeccable`**: Cài đặt và tuân thủ workflow `pbakaus/impeccable` (`init` → `PRODUCT.md`, `shape`, `new-work`, `critique`, `audit`, `polish`) cho giao diện hiện đại, có chủ đích, không "AI slop".
6. **DevOps & Portfolio**: Monorepo gọn gàng, Docker Compose 1 lệnh chạy full stack (`postgres`, `redis`, `backend`, `frontend`), GitHub Actions CI, `README.md` có sơ đồ kiến trúc & ERD.

---

## 2. Cấu trúc thư mục chuẩn (Target Monorepo Layout)

Chuyển đổi từ cấu trúc hiện tại (backend nằm lẫn ở root, frontend bị lồng `frontend/library_management/`, còn file `.zip` và `tmpdist/`) sang cấu trúc chuẩn:

```text
library-management-system/
├── .agent/
│   └── skills/
│       └── impeccable/              # Skill pbakaus/impeccable phục vụ thiết kế lại UI
├── .github/
│   └── workflows/
│       └── ci.yml                   # GitHub Actions: Maven test + Frontend lint/build
├── backend/                         # Spring Boot 4 / Java 17 / Maven
│   ├── .mvn/
│   ├── mvnw
│   ├── mvnw.cmd
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/
│       ├── main/
│       │   ├── java/com/project2/library_management/
│       │   │   ├── config/          # OpenAPI, Redis, Async, Auditing, Scheduling configs
│       │   │   ├── controller/      # REST controllers
│       │   │   ├── dto/
│       │   │   │   ├── request/
│       │   │   │   └── response/    # Bao gồm PageResponse<T>
│       │   │   ├── entity/          # JPA entities + Auditable base
│       │   │   ├── enums/           # UserRole, BorrowStatus, ReservationStatus, FineStatus, NotificationType
│       │   │   ├── event/           # Spring ApplicationEvents & Listeners
│       │   │   ├── exception/       # Custom exceptions + GlobalExceptionHandler
│       │   │   ├── repository/      # JpaRepository + Specification + @Lock/@EntityGraph
│       │   │   ├── scheduler/       # @Scheduled overdue, due-soon, reservation-expiry jobs
│       │   │   ├── security/        # SecurityConfig, JwtService, RefreshToken, Filter
│       │   │   └── service/         # Business logic + Specification builders
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── application-dev.yml
│       │       ├── application-prod.yml
│       │       └── db/migration/    # Flyway SQL migrations (V1__..., V2__...)
│       └── test/
│           ├── java/com/project2/library_management/
│           │   ├── unit/            # JUnit 5 + Mockito
│           │   └── integration/     # MockMvc + Testcontainers (gồm Concurrency test)
│           └── resources/
│               └── application-test.yml
├── frontend/                        # React 19 + Vite (đưa từ frontend/library_management lên trực tiếp)
│   ├── public/
│   ├── index.html
│   ├── package.json
│   ├── vite.config.js
│   ├── eslint.config.js
│   ├── Dockerfile
│   ├── nginx.conf
│   └── src/
│       ├── api/
│       ├── components/
│       ├── features/
│       ├── hooks/
│       ├── layouts/
│       ├── pages/
│       ├── routes/
│       ├── styles/
│       └── utils/
├── docs/
│   ├── PROJECT_INIT.md              # Tài liệu này
│   ├── ROADMAP.md                   # Lộ trình chi tiết theo Branch / Commit / PR
│   └── ARCHITECTURE.md              # Kiến trúc, ERD, State Machine (bổ sung ở Phase cuối)
├── PRODUCT.md                       # Sẽ được tạo qua quy trình impeccable init
├── DESIGN.md                        # Sẽ được tạo qua quy trình impeccable new-work/document
├── docker-compose.yml               # Postgres + Redis + Backend + Frontend
├── .env.example                     # Mẫu biến môi trường (không commit .env thật)
├── .gitignore
└── README.md
```

---

## 3. Tech Stack & Conventions

| Thành phần | Công nghệ | Ghi chú |
|---|---|---|
| **Backend** | Java 17, Spring Boot 4.0.5, Maven | Spring Data JPA, Security, Validation, Scheduling, Actuator |
| **Database** | PostgreSQL 16 + Flyway | Không dùng `ddl-auto=update`, mọi thay đổi schema qua Flyway migration |
| **Cache** | Redis 7 (Spring Cache) | Cache danh mục/tác giả/thống kê + fallback/test profile gọn |
| **API Docs** | `springdoc-openapi` | Swagger UI tại `/swagger-ui.html` |
| **Frontend** | React 19, Vite 8, React Router 7, Axios | UI thiết kế lại từ đầu bằng `pbakaus/impeccable` |
| **Testing** | JUnit 5, Mockito, MockMvc, Testcontainers | Bắt buộc có Concurrency Test đa luồng |
| **Container & CI** | Docker, Docker Compose, GitHub Actions | Chạy toàn bộ stack bằng 1 lệnh + CI check mỗi PR |

---

## 4. Quy trình Git Branch, Commit & Pull Request

Mỗi phase làm trên một **feature/chore branch riêng** tách từ `main`, commit chia nhỏ theo từng phần logic (Conventional Commits), sau đó mở **Pull Request** vào `main`:

- **Format commit**:
  - `chore(...)`: cấu trúc repo, config, docker, CI
  - `docs(...)`: tài liệu, README, diagrams
  - `fix(...)`: sửa lỗi bảo mật, bug logic
  - `feat(...)`: thêm tính năng nghiệp vụ mới
  - `refactor(...)`: tối ưu cấu trúc code, query
  - `test(...)`: unit test, integration test, concurrency test
- **Nguyên tắc**:
  - Không dồn toàn bộ thay đổi vào 1 commit lớn.
  - Mỗi commit phải build/compile sạch trong phạm vi phần việc của nó.
  - Trước khi tạo PR, chạy test/lint/build kiểm tra đầy đủ và ghi rõ checklist trong mô tả PR.
