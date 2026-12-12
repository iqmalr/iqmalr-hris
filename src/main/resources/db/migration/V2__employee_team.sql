CREATE TABLE m_team (
    id          uuid PRIMARY KEY,
    tenant_id   uuid         NOT NULL REFERENCES m_tenant (id),
    name        varchar(100) NOT NULL,
    manager_id  uuid         NOT NULL,
    created_at  timestamp(6),
    updated_at  timestamp(6),
    CONSTRAINT uq_team_name UNIQUE (tenant_id, name)
);

CREATE TABLE m_employee (
    id          uuid PRIMARY KEY,
    tenant_id   uuid         NOT NULL REFERENCES m_tenant (id),
    user_id     uuid         NOT NULL UNIQUE REFERENCES m_user_account (id),
    team_id     uuid REFERENCES m_team (id),
    code        varchar(30)  NOT NULL,
    full_name   varchar(100) NOT NULL,
    phone       varchar(30),
    join_date   date         NOT NULL,
    created_at  timestamp(6),
    updated_at  timestamp(6),
    deleted_at  timestamp(6),
    CONSTRAINT uq_employee_code UNIQUE (tenant_id, code)
);

ALTER TABLE m_team ADD CONSTRAINT fk_team_manager FOREIGN KEY (manager_id) REFERENCES m_employee (id);

CREATE INDEX idx_employee_tenant_team ON m_employee (tenant_id, team_id);
