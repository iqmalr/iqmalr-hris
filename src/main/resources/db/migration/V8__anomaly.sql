CREATE TABLE t_anomaly (
    id             uuid PRIMARY KEY,
    tenant_id      uuid         NOT NULL REFERENCES m_tenant (id),
    employee_id    uuid         NOT NULL REFERENCES m_employee (id),
    track_point_id uuid         NOT NULL REFERENCES t_track_point (id) ON DELETE CASCADE,
    type           varchar(30)  NOT NULL,
    recorded_at    timestamp(6) NOT NULL,
    speed_kmh      double precision,
    created_at     timestamp(6),
    CONSTRAINT uq_anomaly UNIQUE (track_point_id, type)
);

CREATE INDEX idx_anomaly_tenant_time ON t_anomaly (tenant_id, recorded_at);
CREATE INDEX idx_anomaly_employee_time ON t_anomaly (employee_id, recorded_at);
