ALTER TABLE m_tenant ADD COLUMN work_days varchar(7) NOT NULL DEFAULT '12345' CHECK (work_days ~ '^[1-7]{1,7}$');

CREATE TABLE m_leave_type (
    id                   uuid PRIMARY KEY,
    tenant_id            uuid        NOT NULL REFERENCES m_tenant (id),
    name                 varchar(60) NOT NULL,
    annual_quota_days    integer CHECK (annual_quota_days > 0),
    max_days_per_request integer CHECK (max_days_per_request > 0),
    requires_document    boolean     NOT NULL DEFAULT false,
    created_at           timestamp(6),
    updated_at           timestamp(6),
    deleted_at           timestamp(6)
);

CREATE UNIQUE INDEX uq_leave_type_name ON m_leave_type (tenant_id, lower(name)) WHERE deleted_at IS NULL;

INSERT INTO m_leave_type (id, tenant_id, name, annual_quota_days, max_days_per_request, requires_document, created_at, updated_at)
SELECT gen_random_uuid(), t.id, v.name, v.quota, v.max_days, v.doc, now() AT TIME ZONE 'Asia/Jakarta', now() AT TIME ZONE 'Asia/Jakarta'
FROM m_tenant t
CROSS JOIN (VALUES ('Cuti Tahunan', 12, NULL::integer, false),
                   ('Sakit', NULL::integer, NULL::integer, true),
                   ('Izin Duka', NULL::integer, 2, false)) AS v (name, quota, max_days, doc);

CREATE TABLE t_leave_request (
    id            uuid PRIMARY KEY,
    tenant_id     uuid        NOT NULL REFERENCES m_tenant (id),
    employee_id   uuid        NOT NULL REFERENCES m_employee (id),
    leave_type_id uuid        NOT NULL REFERENCES m_leave_type (id),
    start_date    date        NOT NULL,
    end_date      date        NOT NULL,
    days          integer     NOT NULL CHECK (days > 0),
    reason        varchar(500),
    document_note varchar(200),
    status        varchar(20) NOT NULL,
    decided_by    uuid REFERENCES m_user_account (id),
    decided_at    timestamp(6),
    decision_note varchar(500),
    created_at    timestamp(6),
    updated_at    timestamp(6),
    CONSTRAINT ck_leave_request_range CHECK (end_date >= start_date)
);

CREATE INDEX idx_leave_request_tenant_start ON t_leave_request (tenant_id, start_date);
CREATE INDEX idx_leave_request_employee_start ON t_leave_request (employee_id, start_date);
