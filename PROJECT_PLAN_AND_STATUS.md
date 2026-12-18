# Stock Transfer Management — Implementation Plan & Current Status

## 1. Architecture & Easy-Deployment Plan

### System Overview
- **Monorepo layout**:
  - `backend/` — Java 21, Spring Boot 3.3.6, Spring Data JPA, Flyway, PostgreSQL 16 driver, Maven.
  - `frontend/` — React 18, Vite, TypeScript, Tailwind CSS, Lucide icons, Vitest + Testing Library.
  - Root orchestration — `docker-compose.yml`, `.env.example`, and cloud deployment blueprints (`render.yaml`, `frontend/vercel.json`, `backend/fly.toml`).

### Easy-Deployment Design
1. **Zero-config PaaS Database Binding**:
   - `DatabaseUrlEnvironmentPostProcessor` automatically converts standard `DATABASE_URL` (`postgres://` or `postgresql://user:pass@host:port/db`) used by Render, Railway, Fly.io, Neon, and Supabase into Spring Boot's `spring.datasource.url`, `username`, and `password` properties when `SPRING_DATASOURCE_URL` is not explicitly set.
2. **Automatic Schema & Seed Initialization**:
   - Flyway runs `V1__init_schema.sql` (`db/migration`) and `V2__seed_data.sql` (`db/seed`) automatically on application startup so a fresh Postgres database is immediately usable by reviewers.
3. **Single-Command Local Stack (`docker compose up --build`)**:
   - `postgres:16-alpine` with `pg_isready` healthcheck.
   - `backend` multi-stage Docker build waiting for Postgres healthcheck, exposing port `8080` and `/actuator/health`.
   - `frontend` multi-stage Nginx build serving the Vite SPA on port `3000` with `try_files $uri $uri/ /index.html` fallback and reverse-proxying `/api/` and `/actuator/` to `backend:8080` (eliminating local CORS friction).
4. **Cloud Deployment Targets**:
   - **Frontend**: Vercel static build with `frontend/vercel.json` SPA fallback rewrites and `VITE_API_BASE_URL`.
   - **Backend + PostgreSQL**: Render Blueprint (`render.yaml`) or Railway/Fly.io container deployment using `backend/Dockerfile` and managed PostgreSQL.

### Concurrency & Inventory Integrity Plan
- All mutating operations run inside a single `@Transactional` boundary.
- Stock reservations and completions acquire `PESSIMISTIC_WRITE` row locks on `(warehouse_id, product_id)` sorted deterministically by `(warehouseId.toString(), productId.toString())` to prevent deadlocks across concurrent opposing transfers.
- Destination stock rows are idempotently initialized via PostgreSQL `INSERT ... ON CONFLICT (warehouse_id, product_id) DO NOTHING` prior to locking.
- `StockTransfer` uses both `PESSIMISTIC_WRITE` locking during state transitions and `@Version` optimistic locking (`409 CONCURRENT_MODIFICATION`).
- `TransferStateMachine` enforces all legal transitions (`PENDING -> APPROVED/REJECTED/CANCELLED`, `APPROVED -> IN_TRANSIT/CANCELLED`, `IN_TRANSIT -> COMPLETED`) and rejects illegal or duplicate transitions with `422 INVALID_STATUS_TRANSITION`.
- Atomic `COMPLETED` transition decrements source `quantity` and `reserved`, increments destination `quantity`, sets `completed_at`, and appends `TRANSFER_OUT` and `TRANSFER_IN` ledger rows in `stock_movements`.

### Planned Verification
- **Backend tests**: State-machine matrix unit tests + PostgreSQL integration & concurrency tests (warehouse deactivation guard, `422 STOCK_BELOW_RESERVED`, transfer reservation/release/completion math, 20 parallel transfer creations against 100 units → 10 succeed / 10 fail with `INSUFFICIENT_STOCK`, 10 parallel completions → 1 succeeds, invariant assertions).
- **Frontend tests**: New-transfer form validation, status-driven action button visibility, and end-to-end transfer lifecycle flow.

---

## 2. Already Implemented

### Step 1: Monorepo & Container Setup (Completed)
- Git repository initialized with [`.gitignore`](.gitignore) and [`.env.example`](.env.example).
- [`docker-compose.yml`](docker-compose.yml) configuring `postgres`, `backend`, and `frontend` services with healthchecks.
- [`backend/pom.xml`](backend/pom.xml) configured with Java 21, Spring Boot `3.3.6` (Web, Data JPA, Validation, Actuator), Flyway (`flyway-core`, `flyway-database-postgresql`), PostgreSQL driver, and Testcontainers dependencies.
- [`backend/Dockerfile`](backend/Dockerfile) (multi-stage Maven build + non-root `eclipse-temurin:21-jre-alpine` runtime).
- [`frontend/Dockerfile`](frontend/Dockerfile) and [`frontend/nginx.conf.template`](frontend/nginx.conf.template) (multi-stage Node build + Nginx SPA fallback & `/api/` reverse proxy).

### Step 2: Database Schema & Seed Data (Completed)
- [`backend/src/main/resources/application.yml`](backend/src/main/resources/application.yml) configuring JPA (`ddl-auto: validate`), HikariCP, Flyway migration + seed locations, Actuator health, and CORS origins.
- [`backend/src/main/resources/db/migration/V1__init_schema.sql`](backend/src/main/resources/db/migration/V1__init_schema.sql) defining `transfer_number_seq`, `warehouses`, `products`, `warehouse_stock`, `stock_transfers`, `stock_transfer_items`, `transfer_status_history`, and `stock_movements` with check constraints, foreign keys, and indexes.
- [`backend/src/main/resources/db/seed/V2__seed_data.sql`](backend/src/main/resources/db/seed/V2__seed_data.sql) seeding 3 warehouses (`BLR01`, `MUM01`, `DEL01`), 9 products, mathematically consistent `warehouse_stock` balances (including low-stock rows), 6 transfers across all 6 statuses (`COMPLETED`, `IN_TRANSIT`, `APPROVED`, `PENDING`, `REJECTED`, `CANCELLED`), status histories, and `stock_movements`.

### Step 3: Backend Core (Completed)
- **Bootstrap & Config**:
  - [`StockTransferApplication.java`](backend/src/main/java/com/zetwerk/stm/StockTransferApplication.java)
  - [`DatabaseUrlEnvironmentPostProcessor.java`](backend/src/main/java/com/zetwerk/stm/config/DatabaseUrlEnvironmentPostProcessor.java) + [`META-INF/spring.factories`](backend/src/main/resources/META-INF/spring.factories)
  - [`WebConfig.java`](backend/src/main/java/com/zetwerk/stm/config/WebConfig.java)
- **Domain Entities & State Machine**:
  - [`Warehouse.java`](backend/src/main/java/com/zetwerk/stm/domain/Warehouse.java)
  - [`Product.java`](backend/src/main/java/com/zetwerk/stm/domain/Product.java)
  - [`WarehouseStockId.java`](backend/src/main/java/com/zetwerk/stm/domain/WarehouseStockId.java), [`WarehouseStock.java`](backend/src/main/java/com/zetwerk/stm/domain/WarehouseStock.java)
  - [`TransferStatus.java`](backend/src/main/java/com/zetwerk/stm/domain/TransferStatus.java), [`TransferAction.java`](backend/src/main/java/com/zetwerk/stm/domain/TransferAction.java), [`TransferStateMachine.java`](backend/src/main/java/com/zetwerk/stm/domain/TransferStateMachine.java)
  - [`StockTransfer.java`](backend/src/main/java/com/zetwerk/stm/domain/StockTransfer.java), [`StockTransferItem.java`](backend/src/main/java/com/zetwerk/stm/domain/StockTransferItem.java), [`TransferStatusHistory.java`](backend/src/main/java/com/zetwerk/stm/domain/TransferStatusHistory.java)
  - [`MovementType.java`](backend/src/main/java/com/zetwerk/stm/domain/MovementType.java), [`StockMovement.java`](backend/src/main/java/com/zetwerk/stm/domain/StockMovement.java)
- **Exceptions & Error Handling**:
  - [`ErrorCode.java`](backend/src/main/java/com/zetwerk/stm/exception/ErrorCode.java), [`ApiException.java`](backend/src/main/java/com/zetwerk/stm/exception/ApiException.java), [`InsufficientStockException.java`](backend/src/main/java/com/zetwerk/stm/exception/InsufficientStockException.java), [`GlobalExceptionHandler.java`](backend/src/main/java/com/zetwerk/stm/exception/GlobalExceptionHandler.java)
- **Repositories**:
  - [`WarehouseRepository.java`](backend/src/main/java/com/zetwerk/stm/repository/WarehouseRepository.java), [`ProductRepository.java`](backend/src/main/java/com/zetwerk/stm/repository/ProductRepository.java), [`WarehouseStockRepository.java`](backend/src/main/java/com/zetwerk/stm/repository/WarehouseStockRepository.java), [`StockTransferRepository.java`](backend/src/main/java/com/zetwerk/stm/repository/StockTransferRepository.java), [`StockTransferItemRepository.java`](backend/src/main/java/com/zetwerk/stm/repository/StockTransferItemRepository.java), [`TransferStatusHistoryRepository.java`](backend/src/main/java/com/zetwerk/stm/repository/TransferStatusHistoryRepository.java), [`StockMovementRepository.java`](backend/src/main/java/com/zetwerk/stm/repository/StockMovementRepository.java)
- **DTOs**:
  - [`WarehouseDtos.java`](backend/src/main/java/com/zetwerk/stm/dto/WarehouseDtos.java), [`ProductDtos.java`](backend/src/main/java/com/zetwerk/stm/dto/ProductDtos.java), [`TransferDtos.java`](backend/src/main/java/com/zetwerk/stm/dto/TransferDtos.java), [`DashboardDtos.java`](backend/src/main/java/com/zetwerk/stm/dto/DashboardDtos.java)
- **Services**:
  - [`WarehouseService.java`](backend/src/main/java/com/zetwerk/stm/service/WarehouseService.java), [`ProductService.java`](backend/src/main/java/com/zetwerk/stm/service/ProductService.java), [`StockAdjustmentService.java`](backend/src/main/java/com/zetwerk/stm/service/StockAdjustmentService.java), [`TransferService.java`](backend/src/main/java/com/zetwerk/stm/service/TransferService.java), [`DashboardService.java`](backend/src/main/java/com/zetwerk/stm/service/DashboardService.java)
- **REST Controllers**:
  - [`HealthController.java`](backend/src/main/java/com/zetwerk/stm/controller/HealthController.java)
  - [`WarehouseController.java`](backend/src/main/java/com/zetwerk/stm/controller/WarehouseController.java) for warehouse CRUD, stock, adjustments, and movements.
  - [`ProductController.java`](backend/src/main/java/com/zetwerk/stm/controller/ProductController.java) for product CRUD.
  - [`TransferController.java`](backend/src/main/java/com/zetwerk/stm/controller/TransferController.java) for filtered/paginated transfers, detail, workflow actions, and CSV export.
  - [`DashboardController.java`](backend/src/main/java/com/zetwerk/stm/controller/DashboardController.java) for dashboard metrics and configurable low-stock threshold.

### Step 4: Initial Test Coverage (In Progress)
- Added [`TransferStateMachineTest.java`](backend/src/test/java/com/zetwerk/stm/domain/TransferStateMachineTest.java) to verify every status/action combination and the actions exposed for each status.
- PostgreSQL integration and concurrency coverage is still outstanding.

### Step 5: Frontend Foundation (In Progress)
- Added the Vite, React, TypeScript, Tailwind, React Router, and Vitest project configuration under `frontend/`.
- Implemented the responsive application shell and routes for dashboard, warehouses, warehouse inventory/ledger, products, transfer creation, transfer history, and transfer detail/workflow.
- Added client-side transfer validation and focused tests for transfer form validation and status-based action visibility.
- Dependency installation and browser/build validation remain outstanding.

---

## 3. Remaining Work

1. **Complete Step 4 (Backend Tests)**:
   - Add PostgreSQL integration & concurrency tests (`Testcontainers`) for CRUD, deactivation guard, stock adjustments, transfer lifecycle, idempotency/duplicate completion, parallel creation/completion contention, and inventory invariants.
2. **Complete Step 5 (Frontend Validation & Tests)**:
   - Install frontend dependencies, run the production build and Vitest suite, and add an end-to-end transfer lifecycle test.
   - Verify responsive behavior at `360px` and `1280px`.
3. **Step 6 (Deployment Blueprints & Docs)**:
   - Add `render.yaml`, `frontend/vercel.json`, `backend/fly.toml`, `README.md`, and architecture/ERD documentation.
4. **Step 7 (Verification)**:
   - Run Maven backend build & tests, frontend build & Vitest tests, and Docker Compose / end-to-end verification.
