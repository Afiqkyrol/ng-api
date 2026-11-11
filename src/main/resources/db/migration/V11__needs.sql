-- Hunger and tiredness, in game minutes counted from the start of Day 1. NULL for NPCs, and for avatars from older games
-- until their next turn, when the clocks start fresh.
ALTER TABLE dt_character
    ADD COLUMN awake_since_minute BIGINT NULL,
    ADD COLUMN fed_until_minute BIGINT NULL;
