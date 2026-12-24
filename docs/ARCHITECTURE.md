# System Architecture — Library Management System

## 1. High-Level Architecture

```mermaid
flowchart LR
    Client["React 19 + Vite UI<br/>(Nginx / Port 3000)"] -->|REST + Bearer JWT| Security["Spring Security<br/>JwtAuthenticationFilter + @PreAuthorize"]
    Security --> Controllers["REST Controllers<br/>(OpenAPI 3 / Swagger)"]
    Controllers --> Services["Domain Services<br/>(Borrow, Reservation, Fine, Audit, Dashboard)"]
    Services -->|Pessimistic & Optimistic Locks| Postgres[("PostgreSQL 16<br/>Flyway V1..V5")]
    Services -->|@Cacheable / @CacheEvict| Redis[("Redis 7 Cache<br/>(or simple fallback)")]
    Services -->|Spring ApplicationEvent| Listener["LibraryEventListener"]
    Listener --> Postgres
    Scheduler["@Scheduled Daily Jobs"] --> Services
```

---

## 2. Database Entity-Relationship Diagram

```mermaid
erDiagram
    USERS ||--o{ REFRESH_TOKENS : owns
    USERS ||--o{ BORROW_RECORDS : borrows
    USERS ||--o{ RESERVATIONS : reserves
    USERS ||--o{ FINES : owes
    USERS ||--o{ NOTIFICATIONS : receives

    AUTHORS ||--o{ BOOKS : writes
    CATEGORIES ||--o{ BOOKS : classifies
    BOOKS ||--o{ BORROW_RECORDS : tracked_in
    BOOKS ||--o{ RESERVATIONS : queued_for
    BORROW_RECORDS ||--o| FINES : generates

    USERS {
        bigint id PK
        varchar username UK
        varchar role "ADMIN | LIBRARIAN | USER"
    }
    BOOKS {
        bigint id PK
        varchar isbn UK
        int quantity
        int available_quantity
        bigint version "Optimistic Lock"
        varchar cover_url
    }
    BORROW_RECORDS {
        bigint id PK
        varchar status "PENDING | BORROWED | OVERDUE | RETURNED | REJECTED | CANCELLED | LOST"
        int renewal_count
        date borrow_date
        date due_date
        date return_date
    }
    RESERVATIONS {
        bigint id PK
        varchar status "WAITING | READY_FOR_PICKUP | FULFILLED | EXPIRED | CANCELLED"
        timestamp expires_at
    }
    FINES {
        bigint id PK
        numeric amount
        int overdue_days
        varchar status "UNPAID | PAID | WAIVED"
    }
    AUDIT_LOGS {
        bigint id PK
        varchar actor_username
        varchar action
        varchar entity_type
        bigint entity_id
    }
```

---

## 3. Borrow Lifecycle State Machine

```mermaid
stateDiagram-v2
    [*] --> PENDING : Reader requests online
    [*] --> BORROWED : Staff counter checkout
    PENDING --> BORROWED : Librarian approves (deducts stock)
    PENDING --> REJECTED : Librarian rejects
    PENDING --> CANCELLED : Reader cancels
    BORROWED --> BORROWED : Renew (max 2x, no waiting queue, no unpaid fines)
    BORROWED --> OVERDUE : Daily @Scheduled job
    BORROWED --> RETURNED : Librarian confirms return
    OVERDUE --> RETURNED : Librarian confirms return (auto-generates Fine)
    BORROWED --> LOST : Librarian marks lost (decrements total quantity + Fine)
    OVERDUE --> LOST : Librarian marks lost (decrements total quantity + Fine)
```

---

## 4. Key Engineering Decisions

1. **Concurrency Safety (`BorrowRecordService`, `BookRepository`, `BorrowRecordRepository`)**
   - `Book` carries `@Version` for optimistic concurrency protection AND `findByIdForUpdate` (`@Lock(LockModeType.PESSIMISTIC_WRITE)`) executes `SELECT ... FOR UPDATE` inside `@Transactional` when checking and mutating `availableQuantity`.
   - Verified via `BorrowConcurrencyIntegrationTest` with 10 concurrent threads competing for the last copy against real PostgreSQL 16 (Testcontainers).

2. **Security & Session Lifecycle**
   - Public registration (`/auth/register`) strictly enforces `UserRole.USER` regardless of client input.
   - Short-lived JWT Access Tokens paired with DB-backed Refresh Tokens (`refresh_tokens`), rotation on refresh, reuse detection (revoking all user tokens if a revoked token is replayed), and explicit logout revocation.
   - Method-level authorization via `@EnableMethodSecurity` and `@PreAuthorize` for `ADMIN`, `LIBRARIAN`, and `USER`.

3. **Query Performance & Caching**
   - `JpaSpecificationExecutor` (`BookSpecification`, `BorrowRecordSpecification`) supports combined filtering + server-side pagination (`PageResponse<T>`).
   - `@EntityGraph` prevents N+1 queries on `Book`, `BorrowRecord`, `Reservation`, `Fine`, and `Notification`.
   - Redis caching (`CacheConfig`) caches `authors`, `categories`, and `dashboardSummary` with automatic `@CacheEvict` on mutations and `simple` cache fallback for test/local runs without Redis.
