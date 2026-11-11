-- Saved avatars, as on ooc.ai: a name the player is called by and free-text details. One is current and is used when the
-- player presses New Play. A story remembers which ready-made story it was started from, for Continue Play.

CREATE TABLE dt_story_avatar (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(40)  NOT NULL,
    details     VARCHAR(500) NULL,
    is_current  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  DATETIME(6)  NOT NULL,
    maintain_at DATETIME(6)  NULL,
    PRIMARY KEY (id)
);

ALTER TABLE dt_story
    ADD COLUMN preset VARCHAR(40) NULL;
