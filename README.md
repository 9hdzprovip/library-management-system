# Library Management System — Academic Circulation & Catalog Platform

Hệ thống Quản lý Thư viện được nâng cấp toàn diện từ bài toán CRUD cơ bản thành ứng dụng full-stack đạt chuẩn production: **State Machine mượn/trả**, **hàng đợi đặt giữ chỗ FIFO**, **tính phạt tự động**, **Concurrency Control (Pessimistic & Optimistic Locking)**, **JWT Access + Refresh Token Rotation**, **Flyway Migration**, **Redis Cache**, **Testcontainers PostgreSQL + Concurrency Test**, **Swagger OpenAPI**, và **React UI** thiết kế lại theo chuẩn `pbakaus/impeccable`.

---

## Tech Stack

- **Backend**: Java 17, Spring Boot 4.0.5, Spring Data JPA (`Specification`, `@EntityGraph`, `@Lock`), Spring Security (JWT + `@PreAuthorize`), Flyway (`V1`–`V7`), Spring Scheduling, Spring Cache + Redis, `springdoc-openapi` (Swagger UI), Spring Boot Actuator.
- **Database & Cache**: PostgreSQL 16, Redis 7.
- **Frontend**: React 19, Vite 8, React Router 7, Axios (auto refresh-token retry interceptor), `lucide-react`.
- **Testing & DevOps**: JUnit 5, Mockito, MockMvc, Testcontainers PostgreSQL 16 (including multi-threaded concurrency test), Docker & Docker Compose, GitHub Actions CI.

---

## Project Structure

```text
library-management-system/
├── backend/                 # Spring Boot 4 Maven project + Flyway migrations + Dockerfile
├── frontend/                # React 19 + Vite UI + real HUST/CS covers + Nginx Dockerfile
├── docs/
│   ├── PROJECT_INIT.md      # Technical charter & conventions
│   ├── ROADMAP.md           # Branch / Commit / PR delivery roadmap
│   └── ARCHITECTURE.md      # Architecture, Mermaid ERD & Borrow State Machine
├── PRODUCT.md               # Product truth (impeccable init)
├── DESIGN.md                # Prussian Archive & Brass Index design system
├── docker-compose.yml       # Postgres + Redis + Backend + Frontend
├── .env.example             # Environment variable template
└── .github/workflows/ci.yml # CI pipeline (Maven tests + Frontend lint & build)
```

---

## Quick Start with Docker Compose (Recommended)

Đảm bảo Docker Desktop đang chạy, sau đó chạy 1 lệnh duy nhất tại thư mục gốc:

```bash
docker compose up --build
```

Sau khi các service khởi động healthy:

| Service | URL |
|---|---|
| **Frontend Portal** | http://localhost:3000 |
| **Backend REST API** | http://localhost:8080 |
| **Swagger UI (OpenAPI 3)** | http://localhost:8080/swagger-ui.html |
| **Actuator Health** | http://localhost:8080/actuator/health |

### Demo Accounts (Seeded by Flyway `V2__seed_initial_data.sql`)

| Role | Username | Password | Capabilities |
|---|---|---|---|
| **ADMIN** | `admin` | `Admin@123` | Quản lý tài khoản/phân quyền, nhật ký kiểm toán (`audit_logs`), toàn bộ nghiệp vụ |
| **LIBRARIAN** | `librarian` | `Librarian@123` | Duyệt/từ chối phiếu, trả sách, báo mất, thu/miễn giảm phạt, quản lý đầu sách/tác giả/thể loại |
| **USER** | `student1` | `User@123` | Tra cứu đa tiêu chí, gửi yêu cầu mượn, gia hạn, đặt giữ chỗ FIFO, xem khoản phạt & thông báo |

*(Giao diện đăng nhập được giữ sạch như hệ thống thực tế; dùng các tài khoản mẫu ở bảng trên để kiểm thử theo từng vai trò).*

---

## Local Development (Without Docker for App)

1. Khởi chạy PostgreSQL (và Redis nếu muốn `CACHE_TYPE=redis`), cấu hình biến môi trường theo `.env.example`.
2. **Backend**:
   ```bash
   cd backend
   ./mvnw spring-boot:run
   ```
3. **Frontend**:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```

---

## Running Tests & Quality Checks

### Backend (Unit + Integration + Multi-threaded Concurrency Tests)
Yêu cầu Docker đang bật để Testcontainers khởi chạy PostgreSQL 16 tự động:

```bash
cd backend
./mvnw test
```

Bao gồm:
- **16 Unit Tests**: `AuthServiceTest`, `BorrowRecordServiceTest`, `ReservationServiceTest`, `FineServiceTest`.
- **Integration Tests (Testcontainers PostgreSQL 16 + Flyway)**: `LibraryWorkflowIntegrationTest`, `LibraryManagementApplicationTests`.
- **Concurrency Test**: `BorrowConcurrencyIntegrationTest` mô phỏng 10 luồng đồng thời (`ExecutorService` + `CountDownLatch`) cùng mượn bản sách cuối cùng (`availableQuantity = 1`), xác minh đúng 1 giao dịch thành công và tồn kho không bao giờ âm.

### Frontend
```bash
cd frontend
npm run lint
npm run build
```
