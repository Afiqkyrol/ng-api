-- For the reader: which names in a scene are allies or enemies, and how the fight stood when it ended. JSON arrays. NULL for older turns.
ALTER TABLE dt_turn
    ADD COLUMN highlights TEXT NULL,
    ADD COLUMN fight_report TEXT NULL;
