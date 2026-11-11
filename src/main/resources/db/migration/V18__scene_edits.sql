-- The sentences the editor changed in a turn's scene, before and after, as a JSON array. NULL when it changed nothing.
ALTER TABLE dt_turn
    ADD COLUMN scene_edits TEXT NULL;
