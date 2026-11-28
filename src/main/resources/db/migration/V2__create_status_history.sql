-- Phase 5: immutable status trail for tracking.
-- One row per status change; never updated, only inserted.
-- V1 is untouched (applied migrations must never be edited).

CREATE TABLE parcel_status_history (
    id          UUID          PRIMARY KEY,
    parcel_id   UUID          NOT NULL REFERENCES parcels (id),
    status      VARCHAR(50)   NOT NULL,
    description VARCHAR(500),
    changed_at  TIMESTAMP     NOT NULL
);

-- Tracking queries always filter by parcel and sort by time.
CREATE INDEX idx_history_parcel_time ON parcel_status_history (parcel_id, changed_at);
