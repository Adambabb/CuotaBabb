CREATE TABLE  "tenants" (
	"id" UUID NOT NULL,
	"name" VARCHAR(120) NOT NULL,
	"slug" VARCHAR(80) NOT NULL CONSTRAINT uq_tenants_slug UNIQUE,
	"status" VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
	"is_demo" BOOLEAN NOT NULL DEFAULT FALSE,
	"first_steps_completed_at" TIMESTAMPTZ,
	"created_at" TIMESTAMPTZ NOT NULL DEFAULT NOW(),
	"updated_at" TIMESTAMPTZ NOT NULL DEFAULT NOW(),
	PRIMARY KEY("id"),

	CONSTRAINT chk_tenants_status CHECK(status IN ('ACTIVE', 'SUSPENDED'))
);

CREATE TABLE  "users" (
	"id" UUID NOT NULL,
	"tenant_id" UUID NOT NULL,
	"name" VARCHAR(120) NOT NULL,
	"email" VARCHAR(255) NOT NULL,
	"password_hash" VARCHAR(255) NOT NULL,
	"role" VARCHAR(20) NOT NULL,
	"status" VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
	"last_login_at" TIMESTAMPTZ,
	"created_at" TIMESTAMPTZ NOT NULL DEFAULT NOW(),
	"updated_at" TIMESTAMPTZ NOT NULL DEFAULT NOW(),
	PRIMARY KEY("id"),

	CONSTRAINT fk_users_tenant_id FOREIGN KEY("tenant_id") REFERENCES "tenants"("id"),
	CONSTRAINT chk_users_email CHECK (email = LOWER(email)),
	CONSTRAINT chk_users_role CHECK(role IN ('OWNER', 'MANAGER','STAFF')),
	CONSTRAINT chk_users_status CHECK(status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_users_tenant_id ON users (tenant_id);
CREATE UNIQUE INDEX uq_users_email_lower ON users (LOWER(email));

CREATE TABLE  "refresh_tokens" (
	"id" UUID NOT NULL,
	"user_id" UUID NOT NULL,
	"token_hash" VARCHAR(255) NOT NULL CONSTRAINT uq_refresh_tokens_token_hash UNIQUE,
	"expires_at" TIMESTAMPTZ NOT NULL,
	"revoked_at" TIMESTAMPTZ,
	"created_at" TIMESTAMPTZ NOT NULL DEFAULT NOW(),
	"last_used_at" TIMESTAMPTZ,
	"replaced_by_token_id" UUID,
	PRIMARY KEY("id"),

	CONSTRAINT fk_refresh_tokens_user_id FOREIGN KEY("user_id") REFERENCES "users"("id") ON DELETE CASCADE,
	CONSTRAINT fk_refresh_tokens_replaced_by_token_id FOREIGN KEY("replaced_by_token_id") REFERENCES "refresh_tokens"("id") ON DELETE SET NULL 
);

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);

CREATE TABLE  "customers" (
	"id" UUID NOT NULL,
	"tenant_id" UUID NOT NULL,
	"name" VARCHAR(120) NOT NULL,
	"email" VARCHAR(255),
	"phone" VARCHAR(30),
	"status" VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
	"notes" TEXT,
	"created_at" TIMESTAMPTZ NOT NULL DEFAULT NOW(),
	"updated_at" TIMESTAMPTZ NOT NULL DEFAULT NOW(),
	"deleted_at" TIMESTAMPTZ,
	PRIMARY KEY("id"),

	CONSTRAINT fk_customers_tenant_id FOREIGN KEY("tenant_id") REFERENCES "tenants"("id"),
	CONSTRAINT chk_customers_email CHECK (email = LOWER(email)),
	CONSTRAINT chk_customers_status CHECK(status IN ('ACTIVE', 'INACTIVE')),
	CONSTRAINT chk_customers_deleted_at CHECK (deleted_at IS NULL OR status='INACTIVE')

);

CREATE UNIQUE INDEX uq_customers_email_lower ON customers (tenant_id, LOWER(email)) WHERE deleted_at IS NULL AND email IS NOT NULL;
CREATE INDEX idx_customers_tenant_id ON customers (tenant_id);

CREATE TABLE  "service_plans" (
	"id" UUID NOT NULL,
	"tenant_id" UUID NOT NULL,
	"name" VARCHAR(120) NOT NULL,
	"description" TEXT,
	"price_cents" INTEGER NOT NULL,
	"billing_period" VARCHAR(20) NOT NULL,
	"status" VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
	"created_at" TIMESTAMPTZ NOT NULL DEFAULT NOW(),
	"updated_at" TIMESTAMPTZ NOT NULL DEFAULT NOW(),
	PRIMARY KEY("id"),

	CONSTRAINT fk_service_plans_tenant_id FOREIGN KEY("tenant_id") REFERENCES "tenants"("id"),
	CONSTRAINT chk_service_plans_price_cents CHECK(price_cents >= 0),
	CONSTRAINT chk_service_plans_billing_period CHECK(billing_period IN ('MONTHLY', 'QUARTERLY','YEARLY')),
	CONSTRAINT chk_service_plans_status CHECK(status in ('ACTIVE','INACTIVE'))
);

CREATE INDEX idx_service_plans_tenant_id ON service_plans (tenant_id);
CREATE UNIQUE INDEX uq_service_plans_tenant_id_name ON service_plans (tenant_id, name);

CREATE TABLE  "subscriptions" (
	"id" UUID NOT NULL,
	"tenant_id" UUID NOT NULL,
	"customer_id" UUID NOT NULL,
	"service_plan_id" UUID NOT NULL,
	"status" VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
	"price_cents" INTEGER NOT NULL,
	"start_date" DATE NOT NULL,
	"next_billing_date" DATE,
	"end_date" DATE,
	"cancelled_at" TIMESTAMPTZ,
	"created_at" TIMESTAMPTZ NOT NULL DEFAULT NOW(),
	"updated_at" TIMESTAMPTZ NOT NULL DEFAULT NOW(),
	PRIMARY KEY("id"),

	CONSTRAINT fk_subscriptions_customer_id FOREIGN KEY("customer_id") REFERENCES "customers"("id"),
	CONSTRAINT fk_subscriptions_service_plan_id FOREIGN KEY("service_plan_id") REFERENCES "service_plans"("id"),
	CONSTRAINT fk_subscriptions_tenant_id FOREIGN KEY("tenant_id") REFERENCES "tenants"("id"),
	CONSTRAINT chk_subscriptions_status CHECK(status IN ('ACTIVE', 'PAST_DUE','CANCELLED','EXPIRED')),
	CONSTRAINT chk_subscriptions_price_cents CHECK(price_cents >= 0),
	CONSTRAINT chk_subscriptions_next_billing_date CHECK (status NOT IN ('ACTIVE','PAST_DUE') OR next_billing_date IS NOT NULL),
	CONSTRAINT chk_subscriptions_end_date CHECK (end_date IS NULL OR end_date >= start_date)
);

CREATE INDEX idx_subscriptions_tenant_id_customer_id_service_plan_id_status ON subscriptions (tenant_id, customer_id, service_plan_id, status);
CREATE INDEX idx_subscriptions_tenant_id_customer_id ON subscriptions (tenant_id, customer_id);
CREATE UNIQUE INDEX uq_subscriptions_current_per_customer ON subscriptions (tenant_id, customer_id) WHERE status IN ('ACTIVE','PAST_DUE');

CREATE TABLE  "payments" (
	"id" UUID NOT NULL,
	"tenant_id" UUID NOT NULL,
	"subscription_id" UUID NOT NULL,
	"amount_cents" INTEGER NOT NULL,
	"currency" VARCHAR(3) NOT NULL DEFAULT 'EUR',
	"status" VARCHAR(20) NOT NULL DEFAULT 'PENDING',
	"method" VARCHAR(20) NOT NULL,
	"paid_at" TIMESTAMPTZ,
	"stripe_checkout_session_id" VARCHAR(255),
	"stripe_payment_intent_id" VARCHAR(255),
	"created_at" TIMESTAMPTZ NOT NULL DEFAULT NOW(),
	"updated_at" TIMESTAMPTZ NOT NULL DEFAULT NOW(),
	PRIMARY KEY("id"),

	CONSTRAINT fk_payments_tenant_id FOREIGN KEY("tenant_id") REFERENCES "tenants"("id"),
	CONSTRAINT fk_payments_subscription_id FOREIGN KEY("subscription_id") REFERENCES "subscriptions"("id"),

	CONSTRAINT chk_payments_amount_cents CHECK(amount_cents >= 0),
	CONSTRAINT chk_payments_currency CHECK(currency ~ '^[A-Z]{3}$'),
	CONSTRAINT chk_payments_status CHECK(status in ('PENDING','PAID','FAILED','REFUNDED')),
	CONSTRAINT chk_payments_method CHECK(method in ('CASH','CARD','TRANSFER','STRIPE')),
	CONSTRAINT chk_payments_paid_at CHECK ((status NOT IN ('PAID','REFUNDED') OR paid_at IS NOT NULL)),
	CONSTRAINT uq_payments_stripe_checkout_session_id UNIQUE (stripe_checkout_session_id),
	CONSTRAINT uq_payments_stripe_payment_intent_id UNIQUE (stripe_payment_intent_id)
);

CREATE INDEX idx_payments_tenant_id_subscription_id ON payments (tenant_id, subscription_id);

CREATE TABLE  "stripe_events" (
	"id" UUID NOT NULL,
	"stripe_event_id" VARCHAR(255) NOT NULL,
	"tenant_id" UUID,
	"type" VARCHAR(100) NOT NULL,
	"payload" JSONB NOT NULL,
	"processed_at" TIMESTAMPTZ,
	"created_at" TIMESTAMPTZ NOT NULL DEFAULT NOW(),
	PRIMARY KEY("id"),

	CONSTRAINT fk_stripe_events_tenant_id FOREIGN KEY("tenant_id") REFERENCES "tenants"("id") ON DELETE SET NULL,
	CONSTRAINT uq_stripe_events_stripe_event_id UNIQUE (stripe_event_id)
);

CREATE INDEX idx_stripe_events_tenant_id_type ON stripe_events (tenant_id, type);

CREATE TABLE  "audit_logs" (
	"id" UUID NOT NULL,
	"tenant_id" UUID NOT NULL,
	"user_id" UUID,
	"action" VARCHAR(80) NOT NULL,
	"entity_type" VARCHAR(50) NOT NULL,
	"entity_id" UUID,
	"details" JSONB,
	"ip_address" VARCHAR(45),
	"created_at" TIMESTAMPTZ NOT NULL DEFAULT NOW(),
	PRIMARY KEY("id"),

	CONSTRAINT fk_audit_logs_user_id FOREIGN KEY("user_id") REFERENCES "users"("id") ON DELETE SET NULL,
	CONSTRAINT fk_audit_logs_tenant_id FOREIGN KEY("tenant_id") REFERENCES "tenants"("id")
);

CREATE INDEX idx_audit_logs_tenant_id_user_id_created_at ON audit_logs (tenant_id, user_id, created_at);
