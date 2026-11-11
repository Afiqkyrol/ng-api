-- An army or crowd fights as one enemy with a shared HP pool. NULL headcount means a single enemy, which every older row is.
ALTER TABLE dt_encounter_enemy
    ADD COLUMN headcount INT NULL,
    ADD COLUMN start_headcount INT NULL,
    ADD COLUMN chief_enemy_id BIGINT NULL;
