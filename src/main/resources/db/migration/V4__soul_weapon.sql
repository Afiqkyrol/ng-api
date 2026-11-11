-- The avatar's soul-bound starting weapon. It lives on the character rather than in dt_inventory, so nothing can steal,
-- drop or break it. NULL for NPCs and for games created before weapons existed.
ALTER TABLE dt_character
    ADD COLUMN soul_weapon VARCHAR(50) NULL;
