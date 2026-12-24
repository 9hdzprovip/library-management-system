# Roadmap Nâng Cấp — Library Management System

> Lộ trình thực hiện theo từng **Branch → Từng Commit nhỏ → Pull Request** vào `main`.

---

## Tổng quan các Pull Request (PR Plan)

| PR # | Branch | Mục tiêu chính |
|---|---|---|
| **PR #1** | `chore/restructure-and-init` | Chuẩn hóa cấu trúc `backend/` + `frontend/`, xóa file rác, thêm `PROJECT_INIT.md` & `ROADMAP.md`, cài skill `impeccable` |
| **PR #2** | `feat/security-and-flyway` | Vá privilege escalation `/auth/register`, thêm Refresh Token & revoke, tách config `application*.yml` theo env, Flyway migration + seed data, `@PreAuthorize` & chuẩn hóa exception |
| **PR #3** | `feat/core-library-workflows` | State machine phiếu mượn (`PENDING` → `BORROWED` → `OVERDUE` / `RETURNED` / `LOST`), gia hạn sách (`renew`), đặt giữ chỗ FIFO (`reservations`), tính & thu phạt (`fines`), event-driven notifications & `audit_logs` |
| **PR #4** | `feat/concurrency-search-scheduler` | Pessimistic/Optimistic Locking chống race condition, `@Scheduled` job tự động quét quá hạn & nhắc hạn, Pagination + JPA Specification multi-filter, `@EntityGraph` fix N+1, Redis Cache |
| **PR #5** | `test/suite-and-observability` | Unit tests (JUnit 5 + Mockito), Integration & Multi-thread Concurrency tests (Testcontainers PostgreSQL), Swagger/OpenAPI 3, Spring Actuator |
| **PR #6** | `feat/impeccable-ui-redesign` | Thiết kế & code lại toàn bộ UI/UX từ đầu bằng skill `pbakaus/impeccable` (`init` → `PRODUCT.md`, `shape`, `new-work`, `critique`, `audit`, `polish`) tích hợp đầy đủ nghiệp vụ mới |
| **PR #7** | `chore/docker-ci-and-docs` | `Dockerfile` BE/FE, `docker-compose.yml` (Postgres + Redis + BE + FE), GitHub Actions CI, `ARCHITECTURE.md` & `README.md` chuẩn portfolio |

---

## Chi tiết từng Branch & Commit nhỏ

### PR #1 — `chore/restructure-and-init`
1. `docs: add PROJECT_INIT.md and ROADMAP.md`
2. `chore: remove zip archives, tmpdist, and redundant nested package files`
3. `chore: move Spring Boot backend into backend/ directory`
4. `chore: flatten frontend/library_management into frontend/ directory`
5. `chore: install impeccable skill and update .gitignore`
→ **Push & Open PR #1** (verify backend compiles & frontend builds sau khi di chuyển).

### PR #2 — `feat/security-and-flyway`
1. `chore(db): add Flyway dependency and migrate baseline schema to V1__init_schema.sql`
2. `chore(db): add V2__seed_initial_data.sql with sample catalog and test accounts`
3. `chore(config): replace hardcoded application.properties with application.yml profiles and .env.example`
4. `fix(security): enforce default USER role on public registration and add admin user provisioning`
5. `feat(auth): implement refresh_tokens entity, rotation, and logout revocation`
6. `refactor(security): enable @PreAuthorize method security and harden GlobalExceptionHandler`
→ **Push & Open PR #2**.

### PR #3 — `feat/core-library-workflows`
1. `chore(db): add V3__workflow_tables.sql for reservations, fines, audit_logs, and extended borrow/notification columns`
2. `feat(borrow): add request/approve/reject/renew/mark-lost workflow with quota and eligibility checks`
3. `feat(reservation): implement FIFO book reservation queue and auto-hold on book return`
4. `feat(fine): implement overdue fine calculation and payment/waive endpoints`
5. `feat(notification): refactor notifications with type/referenceId and Spring ApplicationEvent listeners`
6. `feat(audit): add audit logging for critical librarian and stock mutations`
→ **Push & Open PR #3**.

### PR #4 — `feat/concurrency-search-scheduler`
1. `feat(concurrency): add @Version optimistic lock and pessimistic write lock on Book stock mutations`
2. `feat(search): implement PageResponse and JPA Specification dynamic filtering for books and borrow records`
3. `perf(jpa): add @EntityGraph to prevent N+1 queries on borrow records, reservations, and fines`
4. `feat(scheduler): add daily @Scheduled jobs for overdue transition, due-soon reminders, and expired reservations`
5. `feat(cache): integrate Redis caching for catalog lookups and dashboard summary metrics`
→ **Push & Open PR #4**.

### PR #5 — `test/suite-and-observability`
1. `chore(docs): integrate springdoc-openapi Swagger UI and Spring Boot Actuator`
2. `test(unit): add unit tests for AuthService, BorrowRecordService, ReservationService, and FineService`
3. `test(integration): configure Testcontainers PostgreSQL and add API end-to-end flow tests`
4. `test(concurrency): add multi-threaded ExecutorService test verifying zero stock corruption under race condition`
→ **Push & Open PR #5**.

### PR #6 — `feat/impeccable-ui-redesign`
1. `docs(ui): run impeccable init and capture PRODUCT.md and surface briefs`
2. `feat(ui): establish new design system, typography, color tokens, and app shell layout`
3. `feat(ui): rebuild Auth pages (Login, Register) with refresh-token session handling`
4. `feat(ui): rebuild Catalog & Book detail experience with multi-filter, pagination, borrow request, and reservation`
5. `feat(ui): rebuild Borrow & Librarian Operations console (pending approvals, renew, return, fines)`
6. `feat(ui): rebuild Dashboard analytics, Notification center, Authors/Categories/Users management`
7. `style(ui): run impeccable critique, audit, and polish pass across desktop and mobile viewports`
→ **Push & Open PR #6**.

### PR #7 — `chore/docker-ci-and-docs`
1. `chore(docker): add multi-stage Dockerfiles for backend and frontend (nginx)`
2. `chore(docker): add docker-compose.yml orchestrating postgres, redis, backend, and frontend`
3. `ci: add GitHub Actions workflow for backend tests, frontend lint/build, and impeccable check`
4. `docs: add ARCHITECTURE.md and rewrite README.md with ERD, state diagram, and demo guide`
→ **Push & Open PR #7**.
