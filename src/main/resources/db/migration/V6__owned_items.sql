-- Owned items too big to carry, such as a corpse, stay at a place. NULL means the avatar is carrying the item.
ALTER TABLE dt_inventory
    ADD COLUMN stored_at_id BIGINT NULL,
    ADD CONSTRAINT fk_dt_inventory_stored_at FOREIGN KEY (stored_at_id) REFERENCES dt_location (id);
