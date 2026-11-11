-- A narrator reply that stopped at the length cap, as on ooc.ai, so the player can "Continue generating" it.

ALTER TABLE dt_story_message
    ADD COLUMN cut_off BOOLEAN NOT NULL DEFAULT FALSE;
