# StockFlow

StockFlow is a warehouse inventory and stock-transfer application. It provides a shared product catalog, warehouse-level stock tracking, transfer approvals, and an audit trail.

> The application has not been deployed yet. Add the live URL here after deployment.

## Features

- Admin and Warehouse Manager accounts with server-enforced permissions.
- Product catalog with SKU, product name, and unit.
- Warehouse inventory with on-hand, reserved, and available quantities.
- Stock adjustments with reasons and a movement ledger.
- Stock transfers with approval, dispatch, receipt, status history, and CSV export.
- Admin dashboards, user management, and audit log.
- Docker Compose setup for the frontend, API, and PostgreSQL database.

## Run locally with Docker

Requirements: Docker Desktop with Docker Compose v2.

From PowerShell in the repository root:

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
notepad .env
```

Set `ADMIN_PASSWORD` to a private password of at least 12 characters, `JWT_SECRET` to a unique random value of at least 32 bytes, and `POSTGRES_PASSWORD` to a database password. Keep `.env` private; it is ignored by Git. Do not use local development values for a deployed environment.

Then build and start the application:

```powershell
docker compose up --build -d
docker compose ps
docker compose logs -f
```

Open the frontend at [http://localhost:3000](http://localhost:3000). The API health check is at [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health).

### First Admin login

On startup, if the database does not already contain an Admin, StockFlow creates one from environment configuration:

- Email: `admin@gmail.com` by default (`ADMIN_EMAIL` can override it).
- Password: the value of `ADMIN_PASSWORD` in `.env`.

The password is hashed before it is stored. The seed runs only if there is no Admin account; changing `ADMIN_PASSWORD` later does not reset an existing account. Choose a unique password for production and supply it through your deployment's secret settings, never through this README or source control.

## Navigate and use StockFlow

### Admin workspace

The sidebar provides:

- **Dashboard** — network-wide warehouse, catalog, stock, low-stock, and transfer summaries.
- **Warehouses** — create and manage locations, open their stock, and record adjustments.
- **Inventory** — review stock levels across all warehouses.
- **Products** — create and edit the shared product catalog.
- **Transfers** — create, review, filter, and export transfers.
- **User management** — create Warehouse Manager accounts, assign each to an active warehouse, set their initial password, update details, or deactivate/reactivate accounts.
- **Audit log** — review important account, inventory, warehouse, and transfer actions.

To create a manager, open **User management**, enter their name, email, initial password (at least 12 characters), and assigned active warehouse, then select **Create manager**. Share that initial password with them through a secure channel.

### Warehouse Manager workspace

Managers see **Dashboard**, **My warehouse**, **Stock movements**, **Products**, and **Transfers**. Their warehouse and stock access is limited to the warehouse assigned by an Admin. The product catalog is read-only for managers.

### Add a product and record stock

1. As an Admin, open **Products → Add product** and enter a unique SKU, product name, and unit. Creating a product adds it to the catalog only; it does not add stock.
2. Open **Warehouses** (Admin) or **My warehouse** (Manager), then open the stock view.
3. Select **Adjust stock**, choose the product, enter a quantity change, and provide a reason.
4. Positive changes add stock; negative changes reduce it. The resulting quantity cannot be negative or lower than units reserved by open transfers.

**On hand** is the recorded quantity. **Reserved** is committed to open transfers. **Available** is what can be used for another transfer (`On hand - Reserved`).

### Transfer stock between warehouses

1. Open **Transfers → New transfer**. Choose an active source and destination warehouse, add products and quantities, and optionally add notes. Managers can only choose their assigned warehouse as the source.
2. Select **Create transfer**. Its status becomes **PENDING** and the requested units are reserved at the source. On-hand stock does not change yet.
3. The destination manager reviews the request and approves or rejects it. A rejection releases the reservation.
4. After approval, the source manager dispatches it; the status changes to **IN_TRANSIT**.
5. Once the goods arrive, the destination manager selects **Complete**. Stock is deducted from the source, added to the destination, the reservation is cleared, and movements are recorded in both warehouses.

Admins can perform transfer actions across warehouses, subject to the transfer's current status. The transfer detail page shows its route, items, status history, comments, and available actions.

## Configuration

| Variable | Purpose |
| --- | --- |
| `ADMIN_EMAIL` | Seeded Admin email; defaults to `admin@gmail.com`. |
| `ADMIN_PASSWORD` | Required password for the initial Admin seed; at least 12 characters. |
| `ADMIN_NAME` | Seeded Admin display name; defaults to `StockFlow Administrator`. |
| `JWT_SECRET` | Required JWT signing key; at least 32 bytes. |
| `JWT_EXPIRATION_MINUTES` | Session token lifetime; defaults to 30 minutes. |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | PostgreSQL database settings. Use a strong password, especially before deployment. |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend origins. |

Use unique, high-entropy values for `ADMIN_PASSWORD`, `JWT_SECRET`, and database credentials in deployment. Keep them in the hosting platform's secret manager. Do not expose the database port or run with the local `.env` settings on a public server.

## Stop, restart, and reset

Stop containers while preserving database data:

```powershell
docker compose down
```

Start them again:

```powershell
docker compose up -d
```

To intentionally erase the local database and its data:

```powershell
docker compose down -v
```

## Troubleshooting

- Check service health and status with `docker compose ps`.
- Follow logs with `docker compose logs -f backend` or `docker compose logs -f frontend`.
- If startup reports missing `ADMIN_PASSWORD`, `JWT_SECRET`, or `POSTGRES_PASSWORD`, set them in `.env` and rerun `docker compose up --build -d`.
- If ports 3000, 5432, or 8080 are already in use, stop the process using the port or change the corresponding Compose port mapping.

See [AUTHENTICATION_SETUP.md](./AUTHENTICATION_SETUP.md) for additional account and deployment notes.
