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
