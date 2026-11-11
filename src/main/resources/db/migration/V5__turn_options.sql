-- The suggested responses for the player after each turn, as a JSON array. NULL for turns played before this existed.
ALTER TABLE dt_turn
    ADD COLUMN suggestions TEXT NULL;
