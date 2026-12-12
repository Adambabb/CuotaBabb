# Decisiones de diseño de CuotaBabb

> Adam valida cada decisión antes de aplicarla.
> Si una decisión cambia, se añade una entrada nueva al registro en vez de reescribir la antigua.

## Decisiones cerradas

| Decisión | Elección | Motivo |
|---|---|---|
| Público | Pymes de servicios | Mercado amplio, problema claro, demo creíble |
| Demo | Academia Nova | Se entiende rápido y no encasilla en gimnasios |
| Arquitectura | Monolito modular | Adecuado para junior; fácil de explicar y desplegar |
| Multitenancy | Esquema compartido con `tenant_id` | Menos complejidad que una base por cliente |
| Aislamiento | `tenant_id` desde el JWT, nunca desde el body | Evita que una empresa lea datos de otra |
| Autenticación | JWT corto + refresh token en cookie HttpOnly | Seguridad razonable y explicable |
| Pagos | Manuales + Stripe test | Se demuestra el flujo sin arriesgar dinero |
| IA en el desarrollo | Tutor socrático y revisor | Aprendizaje y defensa en entrevista |
| Idioma de la UI | Español, preparado para i18n | Usuarios de Madrid y España |
| Idioma del código | Inglés | Convención profesional y entrevistas |
| Idioma de commits | Inglés | Historial legible y estándar |
| Documentación | README principal en inglés + `README.es.md`; plan interno en español | Alcance internacional y comodidad local |
| Despliegue | Backend + Postgres gestionado; frontend estático | Bajo coste y suficiente para el portfolio |
| Usuarios y empresas | Un tenant puede tener varios usuarios; cada usuario pertenece a un solo tenant, sin `memberships`. El primer usuario es `OWNER` y gestiona al resto. | Mantiene simple el modelo y el aislamiento del MVP, pero permite crecimiento. |
| Alta de usuarios | El registro público crea un tenant nuevo y su primer `OWNER` en una transacción. Los `MANAGER` y `STAFF` los crea un `OWNER` dentro del tenant; nunca eligen tenant ni rol. | Evita tenants huérfanos y escalada de privilegios. |
| Usuario con dos empresas | Dos cuentas con emails independientes | Limitación asumida y documentada |
| Diagrama ERD | Imagen `docs/erd.png`; si no coincide con el SQL, manda el SQL | Se ve en cualquier sitio y sirve para el portfolio y el vídeo |
| First Steps | Persistir `tenants.first_steps_completed_at`; se marca al llegar a 4/4 y el bloque no vuelve | Mantiene el contrato y evita que reaparezca al cambiar los datos |
| Fuente de verdad del esquema | `V1_CuotaBabb.sql` hasta que existan las migraciones; después, las migraciones Flyway | Evita mantener dos esquemas a la vez |

## Registro

- **20/11/2026 · Esquema.** El SQL manda sobre el plan y el ERD. Las diferencias entre plan y SQL quedaron cerradas.
- **20/11/2026 · Aislamiento.** Sin FKs compuestas `(id, tenant_id)` ni Row Level Security en el MVP. El aislamiento se garantiza en el servicio, con el `tenant_id` del JWT, y con tests de dos tenants.
- **20/11/2026 · Identificadores y fechas.** UUID generados en Java con `@UuidGenerator`; `updated_at` con JPA auditing, sin trigger de PostgreSQL.
- **20/11/2026 · Migraciones.** Seis migraciones de Flyway por tabla o grupo de tablas, no un único `V1__init.sql`.
- **24/11/2026 · ERD.** El diagrama es una imagen (`docs/erd.png`). Si no coincide con el SQL, manda el SQL.
- **24/11/2026 · Cuándo se crean las migraciones.** Cada una llega con su semana; en la Semana 1 solo `V1__auth.sql`. Una migración ya aplicada no se edita: se crea otra.
- **24/11/2026 · Índices del dashboard.** Se deciden cuando existan las consultas, mirando su `EXPLAIN`, y no antes.
- **02/12/2026 · First Steps.** Se añade `tenants.first_steps_completed_at`; el backend lo marca al alcanzar 4/4 y el bloque no vuelve. El contrato y el SQL quedan alineados.
-  **02/12/2026 · Versiones.** Java 21, Spring Boot 4.1.3, PostgreSQL 18.7
- **09/12/2026 · Usuarios por tenant.** Se corrige la decisión anterior: un tenant puede tener varios usuarios con roles `OWNER`, `MANAGER` y `STAFF`; cada usuario pertenece a un solo tenant y el email sigue siendo único global. El primer usuario es `OWNER` y gestiona al resto. No hay cambios de esquema.
- **09/12/2026 · Alta de usuarios.** El registro público es alta de empresa + `OWNER` y se ejecuta en una transacción. Los `MANAGER` y `STAFF` se crean desde Ajustes por un `OWNER`; el login es común y el tenant/rol salen del usuario autenticado, no del formulario.

## Pendiente de decidir

- Qué se hace con `V1_CuotaBabb.sql` cuando existan las migraciones: borrarlo o conservarlo como documentación (por ejemplo `docs/schema-draft.sql`). Se decide en la Semana 1.
- Los puntos abiertos del esquema (sección 6 del plan), cada uno antes de escribir la migración que lo afecta.

## Documentos

- [Contrato para el wireframe](./wireframe-contract.md)
- [ERD-PNG](./erd.png)
- [ERD-MD](./erd.md)