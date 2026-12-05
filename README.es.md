# CuotaBabb

**Cobra sin perseguir a nadie.**

CuotaBabb es un SaaS multiempresa para que pequeñas empresas de servicios gestionen clientes, planes, suscripciones y cobros desde un único panel.

[English](README.md) | **Español**

> **Estado:** desarrollo temprano. El esqueleto del backend está listo; las funcionalidades de negocio y el frontend aún están pendientes.
> **Plan del proyecto:** [CuotaBabb_Plan.md](./CuotaBabb_Plan.md)

---

## Problema

Academias, gimnasios, clínicas, estudios y consultoras pequeñas gestionan sus cuotas con Excel, WhatsApp y recordatorios manuales. El resultado es habitual:

- clientes que se olvidan de pagar;
- suscripciones vencidas sin control;
- ingresos que no cuadran;
- tiempo perdido persiguiendo recibos;
- poca visibilidad del negocio.

## Usuario objetivo

Pymes de servicios de 1 a 30 empleados:

- academias y centros de formación;
- gimnasios y centros deportivos;
- clínicas y centros de salud;
- estudios creativos;
- consultoras pequeñas;
- centros de estética o bienestar.

## Propuesta de valor

- Clientes, planes, suscripciones y pagos en un solo lugar.
- Control de quién debe pagar y cuándo.
- Cobros recurrentes sin perseguir a nadie.
- Historial y auditoría de las acciones importantes.
- Cada empresa ve únicamente sus propios datos.

## Alcance del MVP

- Registro de empresa y usuario propietario.
- Roles `OWNER`, `MANAGER` y `STAFF`.
- Gestión de clientes.
- Gestión de planes.
- Altas, renovaciones y cancelaciones de suscripciones.
- Pagos manuales y Stripe Checkout en modo test.
- Webhook de Stripe con verificación de firma e idempotencia.
- Dashboard con clientes activos, MRR, vencimientos y pagos recientes.
- Registro de auditoría.
- Demo con datos ficticios de Academia Nova.
- Interfaz responsive en español.

### Fuera del MVP

- Stripe Connect y pagos reales.
- Facturación PDF.
- Clases, reservas o control de acceso.
- App móvil nativa.
- Multi-sucursal.
- Microservicios, Kafka o Kubernetes.
- IA dentro del producto.
- Integraciones con contabilidad.

## Stack previsto

| Capa | Tecnología |
|---|---|
| Backend | Java 21 LTS, Spring Boot 4.1.3, Spring Security, JPA/Hibernate |
| API | REST, Bean Validation, springdoc OpenAPI |
| Base de datos | PostgreSQL 18.7, Flyway |
| Pagos | Stripe Checkout y webhooks en modo test |
| Frontend | React 19, TypeScript, Vite, React Router, TanStack Query |
| Estilos | Tailwind CSS 4 |
| Tests | JUnit 5, MockMvc, Testcontainers, Vitest, Playwright |
| Infraestructura | Docker, Docker Compose, GitHub Actions |
| Despliegue | Backend y PostgreSQL gestionados + frontend estático |

## Arquitectura

Monolito modular con paquetes por funcionalidad:

```text
auth / tenant / user / customer / plan /
subscription / payment / dashboard / audit / demo / common
```

Multitenancy con esquema compartido y `tenant_id` en todas las tablas de negocio. El tenant se obtiene siempre del usuario autenticado, nunca del cuerpo de la petición.

## Modelo de datos

![Modelo de datos de CuotaBabb](docs/erd.png)

Nueve tablas de PostgreSQL con multitenancy de esquema compartido. Las reglas de integridad que el diagrama no muestra (checks, comportamiento de `ON DELETE`, aislamiento entre tenants) están en [docs/erd.md](docs/erd.md).

## Estructura prevista

```text
CuotaBabb/
├── backend/            # API Spring Boot
├── frontend/           # Aplicación React
├── docs/
│   ├── erd.png         # Diagrama del modelo de datos
│   ├── erd.md          # Reglas de integridad
│   └── decisions.md    # Decisiones de diseño
├── .env.example
├── .gitignore
├── docker-compose.yml
├── LICENSE
├── README.md
├── README.es.md
└── CuotaBabb_Plan.md
```

## Desarrollo local

### Base de datos (Docker)

1. Copia la plantilla de variables y pon una contraseña local:

   ```bash
   cp .env.example .env
   ```

2. Arranca PostgreSQL 18.7:

   ```bash
   docker compose up -d
   ```

3. Comprueba que el contenedor está sano:

   ```bash
   docker compose ps
   ```

4. Conéctate a la base de datos:

   ```bash
   docker compose exec db psql -U cuotababb -d cuotababb
   ```

5. Páralo:

   ```bash
   docker compose down      # conserva los datos
   docker compose down -v   # borra el volumen de la base de datos
   ```

### Backend (Spring Boot)

El backend usa el mismo `.env` que Docker, pero Spring Boot no lo carga automáticamente. Carga las variables en tu shell antes de arrancar (PowerShell):

```powershell
Get-Content .env | ForEach-Object {
  if ($_ -match '^\s*([A-Za-z_][A-Za-z0-9_]*)=(.*)$') {
    Set-Item -Path "Env:$($matches[1])" -Value $matches[2]
  }
}
```

Después:

```bash
cd backend
./mvnw spring-boot:run
```

En Windows PowerShell usa `.\mvnw.cmd spring-boot:run`. El perfil `local` está activo por defecto.

Ejecuta los tests con:

```bash
./mvnw test
```

En Windows PowerShell usa `.\mvnw.cmd test`. Los tests usan el perfil `test` y H2.

En Eclipse, añade las mismas variables a la configuración de ejecución.

## Documentación

- [Plan de proyecto y aprendizaje](./CuotaBabb_Plan.md)
- [Modelo de datos y reglas de integridad](docs/erd.md)
- [Decisiones de diseño](docs/decisions.md)
- [Contrato para el wireframe](./docs/wireframe-contract.md)
- `V1_CuotaBabb.sql` es el borrador del esquema hasta que se convierta en migraciones de Flyway.

## Licencia

MIT. Consulta [LICENSE](./LICENSE).
