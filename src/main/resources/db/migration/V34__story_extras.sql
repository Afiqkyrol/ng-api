-- Story mode extras, as one JSON document: the player's status card, the guild board and active contract, and the hidden
-- story arc with its on/off switch. Saved in each turn's snapshot too, so rewind, retry and branch put it back.
ALTER TABLE dt_story
    ADD COLUMN extras LONGTEXT NULL;
