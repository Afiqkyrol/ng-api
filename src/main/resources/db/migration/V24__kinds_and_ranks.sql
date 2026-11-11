-- The levels a kind of monster can have, so an orc is never as strong as a dragon. NULL for kinds from before this, which never vary.
ALTER TABLE dt_monster
    ADD COLUMN level_min INT NULL,
    ADD COLUMN level_max INT NULL;

-- Each enemy's own level and stats, rolled within its kind's range. NULL means it has the kind's own.
ALTER TABLE dt_encounter_enemy
    ADD COLUMN level INT NULL,
    ADD COLUMN stats VARCHAR(255) NULL;

-- Someone far stronger than their job, such as a retired S-rank adventurer keeping a shop.
ALTER TABLE dt_character
    ADD COLUMN hidden_strength BIT(1) NULL;
