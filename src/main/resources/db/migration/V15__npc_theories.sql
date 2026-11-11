-- What someone has guessed about how the avatar does what they do. It's a belief and can be wrong. NULL until they've formed one.
ALTER TABLE dt_character
    ADD COLUMN avatar_theory TEXT NULL;
