# Modelo de datos de CuotaBabb

Diagrama y reglas de integridad del esquema. La fuente de verdad es `V1_CuotaBabb.sql`: si el diagrama o estas reglas no coinciden con el SQL, manda el SQL.

![Diagrama ERD](erd.png)

El diagrama visual es `erd.png`; las longitudes y los valores por defecto exactos están en `V1_CuotaBabb.sql`.

## Reglas de integridad

### Multitenencia y aislamiento

- `tenants` es la raíz. `users`, `customers`, `service_plans`, `subscriptions`, `payments` y `audit_logs` tienen `tenant_id NOT NULL`.
- `stripe_events.tenant_id` es nullable: admite eventos globales de Stripe sin tenant asociado. `ON DELETE SET NULL`.
- `refresh_tokens` no tiene `tenant_id`; su tenant es el del `user_id`. Toda operación debe validar que el usuario y el recurso pertenecen al tenant activo.
- El SQL usa FKs separadas, pero **no garantiza** que `subscriptions.tenant_id` coincida con el tenant de `customer_id` o `service_plan_id`, ni que `payments.tenant_id` coincida con el de `subscription_id`. El backend debe validar cada escritura; como endurecimiento opcional se pueden añadir FKs compuestas `(tenant_id, id)`.
- `users.email` es único **global** (`uq_users_email_lower`): un mismo email no puede existir en dos tenants. Si el producto debe permitir la misma persona en varios tenants, hay que cambiar el índice.
- `customers.email` es único **por tenant**, solo entre clientes no borrados y con email no nulo (`uq_customers_email_lower`). El mismo email puede repetirse en otro tenant o después de una baja lógica.

### Claves y unicidad

- `tenants.slug`.
- `users.email` en minúsculas, global (`uq_users_email_lower`).
- `refresh_tokens.token_hash`.
- `customers (tenant_id, LOWER(email))` donde `deleted_at IS NULL AND email IS NOT NULL`.
- `service_plans (tenant_id, name)`.
- `subscriptions (tenant_id, customer_id)` donde `status IN ('ACTIVE', 'PAST_DUE')`: como máximo una suscripción vigente por cliente y tenant.
- `payments.stripe_checkout_session_id` y `payments.stripe_payment_intent_id`.
- `stripe_events.stripe_event_id`.

### Checks

- `tenants.status IN ('ACTIVE', 'SUSPENDED')`.
- `users.email = LOWER(users.email)`.
- `users.role IN ('OWNER', 'MANAGER', 'STAFF')`.
- `users.status IN ('ACTIVE', 'INACTIVE')`.
- `customers.email = LOWER(customers.email)`.
- `customers.status IN ('ACTIVE', 'INACTIVE')`.
- `customers.deleted_at IS NULL OR customers.status = 'INACTIVE'`.
- `service_plans.price_cents >= 0`.
- `service_plans.billing_period IN ('MONTHLY', 'QUARTERLY', 'YEARLY')`.
- `service_plans.status IN ('ACTIVE', 'INACTIVE')`.
- `subscriptions.status IN ('ACTIVE', 'PAST_DUE', 'CANCELLED', 'EXPIRED')`.
- `subscriptions.price_cents >= 0`.
- `subscriptions.next_billing_date IS NOT NULL` cuando `status IN ('ACTIVE', 'PAST_DUE')`.
- `subscriptions.end_date IS NULL OR subscriptions.end_date >= subscriptions.start_date`.
- `payments.amount_cents >= 0`.
- `payments.currency` cumple `^[A-Z]{3}$`.
- `payments.status IN ('PENDING', 'PAID', 'FAILED', 'REFUNDED')`.
- `payments.method IN ('CASH', 'CARD', 'TRANSFER', 'STRIPE')`.
- `payments.paid_at IS NOT NULL` cuando `status IN ('PAID', 'REFUNDED')`.
- `stripe_events.stripe_event_id` es único y `payload` no es nulo.

### Borrado y comportamiento `ON DELETE`

Por defecto, las FKs sin `ON DELETE` explícito son `NO ACTION`: no se puede borrar un padre con hijos. Las excepciones del SQL son:

- `refresh_tokens.user_id` → `users`: `ON DELETE CASCADE`.
- `refresh_tokens.replaced_by_token_id` → `refresh_tokens`: `ON DELETE SET NULL`.
- `stripe_events.tenant_id` → `tenants`: `ON DELETE SET NULL`.
- `audit_logs.user_id` → `users`: `ON DELETE SET NULL`.

En la aplicación se evita el borrado físico:

- `tenants`: se suspenden con `status = 'SUSPENDED'`; no se borran.
- `users`: se desactivan con `status = 'INACTIVE'`; se revocan sus `refresh_tokens`; no se borran.
- `customers`: baja lógica con `deleted_at` y `status = 'INACTIVE'`; las suscripciones y pagos históricos se conservan; no se borran.
- `service_plans`: se desactivan con `status = 'INACTIVE'`; no se borran.
- `subscriptions`: se cancelan o expiran con `status` y `cancelled_at`; no se borran.
- `payments`: se conservan; un reembolso se representa con `status = 'REFUNDED'`; no se borran.

La baja lógica de un cliente libera su email para un cliente nuevo del mismo tenant, pero mantiene el histórico de suscripciones y pagos.

### Suscripciones

- `price_cents` se copia del plan en el momento de crear la suscripción y queda congelado: los cambios posteriores en `service_plans.price_cents` no alteran las suscripciones existentes.
- `start_date` es obligatoria. `next_billing_date` es obligatoria para `ACTIVE` y `PAST_DUE`. `end_date` y `cancelled_at` son opcionales.
- Solo puede haber una suscripción `ACTIVE` o `PAST_DUE` por cliente y tenant; las `CANCELLED` y `EXPIRED` quedan como histórico.
- `PAST_DUE` indica un cobro fallido o pendiente de regularizar; no elimina la suscripción.

### Pagos

- Todo pago referencia una suscripción (`subscription_id NOT NULL`); no hay pagos sueltos asociados solo a un cliente.
- `amount_cents`, `currency`, `method` y `status` son obligatorios. `currency` usa tres letras mayúsculas (`EUR` por defecto).
- `paid_at` es obligatorio para `PAID` y `REFUNDED`.
- Los identificadores de Stripe (`stripe_checkout_session_id`, `stripe_payment_intent_id`) son únicos cuando existen.
- El pago no se borra: se corrige con su estado (`FAILED`, `REFUNDED`, etc.).

### Refresh tokens

- Solo se guarda el hash (`token_hash`), nunca el token en claro.
- `token_hash` es único; `expires_at` es obligatorio; `revoked_at` y `last_used_at` son opcionales.
- La rotación usa `replaced_by_token_id`; al borrar un usuario sus tokens se eliminan en cascada (`ON DELETE CASCADE`).
- La revocación se hace con `revoked_at`; no se reutiliza un token revocado.

### Stripe

- `stripe_events.stripe_event_id` es único: la ingesta es idempotente.
- `tenant_id` puede ser nulo para eventos globales; `payload` guarda el evento completo; `processed_at` marca el procesamiento.
- Los IDs de Stripe de `payments` son únicos para evitar duplicados de checkout o payment intent.

### Auditoría

- `audit_logs` es append-only: no se actualiza ni se borra desde la aplicación.
- `tenant_id` es obligatorio; `user_id` es nullable para acciones del sistema y pasa a `NULL` si se borra el usuario.
- Guarda `action`, `entity_type`, `entity_id`, `details` e `ip_address`; `created_at` es la marca temporal.

### Demo y First Steps

- `tenants.is_demo` marca un tenant de demostración; el seed y el banner son reglas de producto, no del esquema.
- `tenants.first_steps_completed_at` es nullable. El backend lo rellena con NOW() cuando el tenant alcanza 4/4; si no es NULL, el bloque First Steps no se muestra nunca más. El seed de demo lo marca.