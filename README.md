# StockFlow

StockFlow is a warehouse inventory and stock-transfer management application. It helps administrators and warehouse managers manage products, warehouse stock, stock movements, and transfers.

## Live application

- **Frontend:** [https://stock-transfer-management-nine.vercel.app/](https://stock-transfer-management-nine.vercel.app/)
- **Backend health:** [https://stock-transfer-management-djut.onrender.com/actuator/health](https://stock-transfer-management-djut.onrender.com/actuator/health)
- **Database:** PostgreSQL hosted on Supabase.

## Sign in

There is **no public registration**. An administrator account is seeded automatically by the backend using the deployment's configured admin credentials. Sign in with the credentials configured for that deployment; Admin: email: admin@gmail.com, password: Admin@123456.

Warehouse managers should not register either. An administrator creates their accounts and provides their login credentials. Contact the administrator if you need access or a password reset.

## Features

- Admin and Warehouse Manager roles with role-based access.
- Product catalog and inventory by warehouse.
- Stock adjustments with reasons and movement history.
- Stock transfers with approval, dispatch, receipt, status history, and CSV export.
- Admin dashboards, warehouse and user management, and audit log.

## Run locally with Docker

Requirements: Docker Desktop with Docker Compose v2.

In PowerShell, from the repository root, create a local environment file:

```powershell
Copy-Item .env.example .env
notepad .env
```

Set `ADMIN_PASSWORD` to a private password of at least 12 characters, `JWT_SECRET` to a unique secret of at least 32 bytes, and `POSTGRES_PASSWORD` to a database password. Keep `.env` private; never commit it or use local development secrets in production.

Start the services:

```powershell
docker compose up --build -d
docker compose ps
```

Open the frontend at [http://localhost:3000](http://localhost:3000). The local API health endpoint is [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health).

The Compose setup uses a local PostgreSQL container. The deployed application uses its PostgreSQL database hosted on Supabase.

### Local admin account

On startup, if the database does not already contain an Admin, the backend creates one using `ADMIN_EMAIL` and `ADMIN_PASSWORD` from `.env`. The example email is `admin@gmail.com`; set a private password yourself. The password is hashed before it is stored. The seed does not replace an existing Admin account or reset its password.

## Using the application

### Admin

Admins can manage warehouses, products, inventory, transfers, users, and the audit log. To create a warehouse manager, open **User management**, enter their details, assign an active warehouse, and set an initial password. Share the login credentials securely with the manager.

### Warehouse Manager

Managers can access stock and transfer workflows for their assigned warehouse. Their account and login credentials must be provided by an Admin.

### Inventory and transfers

Create products in the product catalog, then use a warehouse's stock view to record adjustments with a reason. **On hand** is the recorded quantity; **reserved** is committed to open transfers; **available** is on hand minus reserved.

Create a transfer by selecting source and destination warehouses and adding products and quantities. A pending transfer reserves stock at the source. After approval, the source manager dispatches it; the destination manager completes it on arrival. Rejected transfers release their reservation.

### Sample usage and end-to-end test

Use a local or test environment with sample data so the walkthrough does not change production inventory.

1. Sign in as an Admin. Create two active warehouses, `WH-A` and `WH-B`, and a product such as `DEMO-001` (unit: `each`).
2. Open `WH-A`, adjust `DEMO-001` by **+20**, and provide a reason such as `Initial test stock`.
3. In **User management**, create a manager assigned to `WH-A` and another assigned to `WH-B`. Sign in as the source manager.
4. Open **Transfers → New transfer**. Select `WH-A` as the source, `WH-B` as the destination, request **5** units of `DEMO-001`, and create the transfer.
   - Expected: the transfer is **PENDING**. In `WH-A`, on hand remains 20, reserved is 5, and available is 15.
5. Sign in as the destination manager and approve the transfer. Sign in as the source manager and dispatch it. Then sign in as the destination manager and complete it.
   - Expected: the transfer is **COMPLETED**. `WH-A` has 15 on hand and 0 reserved; `WH-B` has 5 on hand. Check the stock movements for both warehouses.
6. To test rejection, create another transfer from `WH-A` to `WH-B` and reject it as the destination manager.
   - Expected: the transfer is **REJECTED** and its reservation is released; on-hand quantities do not change.

## Configuration

| Variable | Purpose |
| --- | --- |
| `ADMIN_EMAIL` | Email for the initially seeded Admin; defaults to `admin@gmail.com`. |
| `ADMIN_PASSWORD` | Password for the initial Admin seed; required, 12–72 UTF-8 bytes. |
| `ADMIN_NAME` | Display name for the initially seeded Admin. |
| `JWT_SECRET` | Required JWT signing secret; at least 32 bytes. |
| `JWT_EXPIRATION_MINUTES` | JWT lifetime in minutes; defaults to 30. |
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | PostgreSQL connection settings. Configure these for the Supabase database in the deployed backend environment. |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Local PostgreSQL settings used by Docker Compose. |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend origins. |
| `VITE_API_BASE_URL` | Frontend API base URL; configure it to the deployed backend API when building the separately hosted frontend. |

Store production credentials in the hosting platforms' secret/environment settings, not in this README or source control. The database is hosted on Supabase.

## Useful local commands

```powershell
docker compose logs -f backend
docker compose logs -f frontend
docker compose down
```

`docker compose down` stops the services but preserves the local database volume. To intentionally remove the local database and its data, run `docker compose down -v`.
