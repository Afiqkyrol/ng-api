-- Suggested replies the game threw out for a turn, and why, as a JSON array. NULL when none were.
ALTER TABLE dt_turn
    ADD COLUMN rejected_options TEXT NULL;
