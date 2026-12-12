CREATE TABLE m_tenant (
    id          uuid PRIMARY KEY,
    code        varchar(30)  NOT NULL UNIQUE,
    name        varchar(100) NOT NULL,
    created_at  timestamp(6),
    updated_at  timestamp(6)
);

CREATE TABLE m_user_account (
    id          uuid PRIMARY KEY,
    tenant_id   uuid REFERENCES m_tenant (id),
    username    varchar(50)  NOT NULL UNIQUE,
    password    varchar(255) NOT NULL,
    role        varchar(255) NOT NULL,
    created_at  timestamp(6),
    updated_at  timestamp(6),
    deleted_at  timestamp(6),
    CONSTRAINT ck_user_account_tenant CHECK ((role = 'ROLE_SUPER_ADMIN') = (tenant_id IS NULL))
);

CREATE INDEX idx_user_account_tenant ON m_user_account (tenant_id);
