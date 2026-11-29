-- Phase 7: ownership links. Applied migrations (V1–V3) are untouched.
-- Both columns stay NULLABLE so existing parcels/riders keep working;
-- new rows are always linked by the secured service layer.

-- Who owns each parcel (customer isolation + tracking authorization).
ALTER TABLE parcels ADD COLUMN owner_id UUID REFERENCES users (id);
CREATE INDEX idx_parcels_owner_id ON parcels (owner_id);

-- Which login owns each dispatch-rider profile (one login per profile).
ALTER TABLE dispatch_riders ADD COLUMN user_id UUID UNIQUE REFERENCES users (id);
CREATE INDEX idx_riders_user_id ON dispatch_riders (user_id);
