# CuotaBabb

**Get paid without chasing anyone.**

CuotaBabb is a multi-tenant SaaS that helps small service businesses manage customers, plans, subscriptions and payments from a single dashboard.

**English** | [Español](README.es.md)

> **Status:** early development. Backend scaffolding is in place; business features and frontend are still pending.
> **Project plan (Spanish):** [CuotaBabb_Plan.md](./CuotaBabb_Plan.md)

---

## Problem

Academies, gyms, clinics, studios and small consultancies manage their fees with spreadsheets, WhatsApp and manual reminders. The usual result:

- customers forget to pay;
- subscriptions expire without control;
- revenue does not add up;
- time is wasted chasing invoices;
- the business has little visibility.

## Target users

Service SMBs with 1 to 30 employees:

- academies and training centres;
- gyms and sports centres;
- clinics and health centres;
- creative studios;
- small consultancies;
- beauty and wellness centres.

## Value proposition

- Customers, plans, subscriptions and payments in one place.
- Know who owes money and when.
- Recurring payments without chasing anyone.
- History and audit trail for important actions.
- Each company only sees its own data.

## MVP scope

- Company and owner registration.
- Roles: `OWNER`, `MANAGER` and `STAFF`.
- Customer management.
- Plan management.
- Create, renew and cancel subscriptions.
- Manual payments and Stripe Checkout in test mode.
- Stripe webhook with signature verification and idempotency.
- Dashboard with active customers, MRR, upcoming renewals and recent payments.
- Audit log.
- Demo with fictional Academia Nova data.
- Responsive Spanish UI.

### Out of scope

- Stripe Connect and real payments.
- PDF invoicing.
- Classes, bookings or access control.
- Native mobile app.
- Multiple locations.
- Microservices, Kafka or Kubernetes.
- AI inside the product.
- Accounting integrations.

## Planned stack

| Layer | Technology |
|---|---|
| Backend | Java 21 LTS, Spring Boot 4.1.3, Spring Security, JPA/Hibernate |
| API | REST, Bean Validation, springdoc OpenAPI |
| Database | PostgreSQL 18.7, Flyway |
| Payments | Stripe Checkout and webhooks in test mode |
| Frontend | React 19, TypeScript, Vite, React Router, TanStack Query |
| Styling | Tailwind CSS 4 |
| Testing | JUnit 5, MockMvc, Testcontainers, Vitest, Playwright |
| Infrastructure | Docker, Docker Compose, GitHub Actions |
| Deployment | Managed backend and PostgreSQL + static frontend |

## Architecture

Modular monolith with feature-based packages:

```text
auth / tenant / user / customer / plan /
subscription / payment / dashboard / audit / demo / common
```

Shared-schema multitenancy with `tenant_id` on every business table. The tenant is always derived from the authenticated user, never from the request body.

## Data model

![CuotaBabb data model](docs/erd.png)

Nine PostgreSQL tables with shared-schema multitenancy. Integrity rules the diagram cannot show (checks, `ON DELETE` behaviour, tenant isolation) are listed in [docs/erd.md](docs/erd.md) (Spanish).

## Planned structure

```text
CuotaBabb/
├── backend/            # Spring Boot API
├── frontend/           # React application
├── docs/
│   ├── erd.png         # Data model diagram
│   ├── erd.md          # Integrity rules (Spanish)
│   └── decisions.md    # Design decisions (Spanish)
├── .env.example
├── .gitignore
├── docker-compose.yml
├── LICENSE
├── README.md
├── README.es.md
└── CuotaBabb_Plan.md
```

## Local development

### Database (Docker)

1. Copy the environment template and set a local password:

   ```bash
   cp .env.example .env
   ```

2. Start PostgreSQL 18.7:

   ```bash
   docker compose up -d
   ```

3. Check that the container is healthy:

   ```bash
   docker compose ps
   ```

4. Connect to the database:

   ```bash
   docker compose exec db psql -U cuotababb -d cuotababb
   ```

5. Stop it:

   ```bash
   docker compose down      # keeps data
   docker compose down -v   # deletes the database volume
   ```

### Backend (Spring Boot)

The backend uses the same `.env` as Docker, but Spring Boot does not load it automatically. Load the variables in your shell before starting (PowerShell):

```powershell
Get-Content .env | ForEach-Object {
  if ($_ -match '^\s*([A-Za-z_][A-Za-z0-9_]*)=(.*)$') {
    Set-Item -Path "Env:$($matches[1])" -Value $matches[2]
  }
}
```

Then:

```bash
cd backend
./mvnw spring-boot:run
```

On Windows PowerShell use `.\mvnw.cmd spring-boot:run`. The `local` profile is active by default.

Run the tests with:

```bash
./mvnw test
```

On Windows PowerShell use `.\mvnw.cmd test`. Tests use the `test` profile and H2.

In Eclipse, add the same variables to the run configuration.

## Documentation

- [Project and learning plan](./CuotaBabb_Plan.md) (Spanish)
- [Data model and integrity rules](docs/erd.md) (Spanish)
- [Design decisions](docs/decisions.md) (Spanish)
- [Wireframe Contract](./docs/wireframe-contract.md) (Spanish)
- `V1_CuotaBabb.sql` is the draft schema until it becomes Flyway migrations.

## License

MIT. See [LICENSE](./LICENSE).
