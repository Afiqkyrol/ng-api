-- What an NPC carries and can do, shown on their sheet once appraised. NULL for NPCs from before this.
ALTER TABLE dt_character
    ADD COLUMN gear VARCHAR(255) NULL,
    ADD COLUMN skills VARCHAR(255) NULL;
