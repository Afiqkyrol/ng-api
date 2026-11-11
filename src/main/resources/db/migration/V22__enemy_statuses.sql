-- Status effects on an enemy, such as "burn:3,slow:2". NPC skills are real powers now, so the free-text column goes.
ALTER TABLE dt_encounter_enemy
    ADD COLUMN statuses VARCHAR(255) NULL;

ALTER TABLE dt_character
    DROP COLUMN skills;
