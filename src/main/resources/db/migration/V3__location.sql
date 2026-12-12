CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE m_location (
    id            uuid PRIMARY KEY,
    tenant_id     uuid             NOT NULL REFERENCES m_tenant (id),
    type          varchar(20)      NOT NULL,
    name          varchar(100)     NOT NULL,
    address       varchar(255),
    latitude      double precision NOT NULL CHECK (latitude BETWEEN -90 AND 90),
    longitude     double precision NOT NULL CHECK (longitude BETWEEN -180 AND 180),
    radius_meters integer          NOT NULL CHECK (radius_meters BETWEEN 10 AND 1000),
    created_by    uuid             NOT NULL REFERENCES m_user_account (id),
    created_at    timestamp(6),
    updated_at    timestamp(6),
    deleted_at    timestamp(6),
    geog          geography(Point, 4326) GENERATED ALWAYS AS (ST_SetSRID(ST_MakePoint(longitude, latitude), 4326)::geography) STORED
);

CREATE INDEX idx_location_tenant_type ON m_location (tenant_id, type);
CREATE INDEX idx_location_geog ON m_location USING GIST (geog);
