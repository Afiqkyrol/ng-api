-- Who a scene picture shows (the player, 2026-11-26: the gallery filters by character). Null for a picture of a place,
-- and for pictures drawn before this; the gallery matches those to a person by their picture tags.

ALTER TABLE dt_story_image ADD COLUMN person VARCHAR(200) NULL AFTER message_id;
