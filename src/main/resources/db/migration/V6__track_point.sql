CREATE TABLE t_track_point (
    id              uuid PRIMARY KEY,
    tenant_id       uuid             NOT NULL REFERENCES m_tenant (id),
    employee_id     uuid             NOT NULL REFERENCES m_employee (id),
    attendance_id   uuid             NOT NULL REFERENCES t_attendance (id),
    point_id        uuid             NOT NULL,
    recorded_at     timestamp(6)     NOT NULL,
    latitude        double precision NOT NULL CHECK (latitude BETWEEN -90 AND 90),
    longitude       double precision NOT NULL CHECK (longitude BETWEEN -180 AND 180),
    accuracy_meters double precision NOT NULL,
    created_at      timestamp(6),
    CONSTRAINT uq_track_point UNIQUE (employee_id, point_id)
);

CREATE INDEX idx_track_point_employee_time ON t_track_point (employee_id, recorded_at);
CREATE INDEX idx_track_point_tenant_time ON t_track_point (tenant_id, recorded_at);
