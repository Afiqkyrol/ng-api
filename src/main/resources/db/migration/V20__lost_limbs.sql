-- Limbs taken from an enemy in a fight, such as "right arm:cut off". On a person it's also kept on their character, because it's permanent.
ALTER TABLE dt_encounter_enemy
    ADD COLUMN injuries VARCHAR(255) NULL;

ALTER TABLE dt_character
    ADD COLUMN injuries VARCHAR(255) NULL;
