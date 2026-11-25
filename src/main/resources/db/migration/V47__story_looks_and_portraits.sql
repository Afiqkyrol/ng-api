-- How each person of a story is drawn (the player, 2026-11-25), in three kinds of tags: body (fixed: face, hair, eyes,
-- skin, figure; shown in every picture), intimate (fixed too, but only in a picture where that part of them is bare),
-- and outfit (what they wear now, changed by the story). first_outfit is the outfit they were first seen in, never
-- changed, for their portrait. character_id is their card's row, when they have one; name is how pictures find them.

CREATE TABLE dt_story_look (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    story_id      BIGINT        NOT NULL,
    character_id  BIGINT        NULL,
    name          VARCHAR(200)  NOT NULL,
    sex           VARCHAR(10)   NULL,
    adult         BIT(1)        NOT NULL DEFAULT b'1',
    body          TEXT          NOT NULL,
    intimate      TEXT          NULL,
    outfit        TEXT          NULL,
    first_outfit  TEXT          NULL,
    created_at    DATETIME(6)   NOT NULL,
    maintain_at   DATETIME(6)   NULL,
    PRIMARY KEY (id),
    KEY idx_dt_story_look_story (story_id),
    CONSTRAINT fk_dt_story_look_story FOREIGN KEY (story_id) REFERENCES dt_story (id) ON DELETE CASCADE,
    CONSTRAINT fk_dt_story_look_character FOREIGN KEY (character_id) REFERENCES dt_story_character (id) ON DELETE SET NULL
) ENGINE = InnoDB;

-- A person's portrait, made on request from their body tags and first outfit; one per look, replaced when redrawn.
CREATE TABLE dt_story_portrait (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    story_id      BIGINT        NOT NULL,
    look_id       BIGINT        NOT NULL,
    prompt        TEXT          NOT NULL,
    content_type  VARCHAR(50)   NOT NULL,
    data          LONGBLOB      NOT NULL,
    created_at    DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_dt_story_portrait_look (look_id),
    CONSTRAINT fk_dt_story_portrait_story FOREIGN KEY (story_id) REFERENCES dt_story (id) ON DELETE CASCADE,
    CONSTRAINT fk_dt_story_portrait_look FOREIGN KEY (look_id) REFERENCES dt_story_look (id) ON DELETE CASCADE
) ENGINE = InnoDB;
