CREATE TABLE t_visit (
    id                       uuid PRIMARY KEY,
    tenant_id                uuid         NOT NULL REFERENCES m_tenant (id),
    employee_id              uuid         NOT NULL REFERENCES m_employee (id),
    location_id              uuid         NOT NULL REFERENCES m_location (id),
    planned_date             date         NOT NULL,
    status                   varchar(20)  NOT NULL,
    check_in_at              timestamp(6),
    check_in_latitude        double precision,
    check_in_longitude       double precision,
    check_in_accuracy_meters double precision,
    completed_at             timestamp(6),
    notes                    varchar(2000),
    created_at               timestamp(6),
    updated_at               timestamp(6)
);

CREATE UNIQUE INDEX uq_visit_in_progress ON t_visit (employee_id) WHERE status = 'IN_PROGRESS';
CREATE INDEX idx_visit_tenant_date ON t_visit (tenant_id, planned_date);
CREATE INDEX idx_visit_employee_date ON t_visit (employee_id, planned_date);
