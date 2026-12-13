CREATE TABLE t_target (
    id            uuid PRIMARY KEY,
    tenant_id     uuid    NOT NULL REFERENCES m_tenant (id),
    employee_id   uuid    NOT NULL REFERENCES m_employee (id),
    month         date    NOT NULL CHECK (EXTRACT(DAY FROM month) = 1),
    visits_target integer NOT NULL CHECK (visits_target > 0),
    created_at    timestamp(6),
    updated_at    timestamp(6),
    CONSTRAINT uq_target UNIQUE (employee_id, month)
);

CREATE INDEX idx_target_tenant_month ON t_target (tenant_id, month);
