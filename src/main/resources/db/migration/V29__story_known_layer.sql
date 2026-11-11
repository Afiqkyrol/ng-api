-- Two layers per record, as ooc.ai keeps them: the card or body is the narrator's full truth, and known is what the avatar has
-- actually learned. The records panel shows only known, so hidden agendas and secret goals stay hidden until the story reveals them.
-- NULL means a record from before this change, which the panel still shows as its full card or body.

ALTER TABLE dt_story_character
    ADD COLUMN known LONGTEXT NULL;

ALTER TABLE dt_story_entry
    ADD COLUMN known LONGTEXT NULL;
