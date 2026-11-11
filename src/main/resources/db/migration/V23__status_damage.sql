-- What a burn, poison or bleed does each turn, set by whoever caused it and reduced by the target's affinity. NULL for every other status.
ALTER TABLE dt_active_status
    ADD COLUMN damage_per_turn INT NULL;
