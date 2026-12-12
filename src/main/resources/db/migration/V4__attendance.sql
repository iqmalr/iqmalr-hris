CREATE TABLE t_attendance (
    id                       uuid PRIMARY KEY,
    tenant_id                uuid             NOT NULL REFERENCES m_tenant (id),
    employee_id              uuid             NOT NULL REFERENCES m_employee (id),
    check_in_at              timestamp(6)     NOT NULL,
    check_in_latitude        double precision NOT NULL,
    check_in_longitude       double precision NOT NULL,
    check_in_accuracy_meters double precision NOT NULL,
    check_in_location_id     uuid             NOT NULL REFERENCES m_location (id),
    check_out_at             timestamp(6),
    check_out_latitude       double precision,
    check_out_longitude      double precision,
    check_out_accuracy_meters double precision,
    check_out_in_office      boolean,
    created_at               timestamp(6),
    updated_at               timestamp(6),
    CONSTRAINT ck_attendance_order CHECK (check_out_at IS NULL OR check_out_at >= check_in_at)
);

CREATE UNIQUE INDEX uq_attendance_open ON t_attendance (employee_id) WHERE check_out_at IS NULL;
CREATE INDEX idx_attendance_tenant_checkin ON t_attendance (tenant_id, check_in_at);
CREATE INDEX idx_attendance_employee_checkin ON t_attendance (employee_id, check_in_at);
