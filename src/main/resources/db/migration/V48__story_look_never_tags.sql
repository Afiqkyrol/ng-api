-- The player's own negative tags for a person (2026-11-26): what is never drawn in their pictures, added to the
-- negative prompt of every picture and portrait of them.

ALTER TABLE dt_story_look ADD COLUMN never_tags TEXT NULL AFTER first_outfit;
