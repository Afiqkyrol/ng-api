-- The in-game day of each logged change, for the player's ledger. NULL for changes logged before this existed.
ALTER TABLE dt_stat_log
    ADD COLUMN game_day INT NULL;
