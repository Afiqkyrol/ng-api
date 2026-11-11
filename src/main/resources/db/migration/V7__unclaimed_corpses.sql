-- A defeated enemy leaves a corpse nobody owns yet, at the place it fell. It stays NULL for enemies that left no corpse,
-- and goes back to NULL once the corpse is claimed or the avatar leaves that place.
ALTER TABLE dt_encounter_enemy
    ADD COLUMN corpse_location_id BIGINT NULL,
    ADD CONSTRAINT fk_dt_encounter_enemy_corpse_location FOREIGN KEY (corpse_location_id) REFERENCES dt_location (id);
