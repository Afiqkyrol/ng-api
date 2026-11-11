-- Free story mode: a chat-style story with no stats. The narrator writes prose, and a second AI call keeps
-- the records (character cards, relationships, world state, memories) so the story stays consistent.

CREATE TABLE dt_story (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    title          VARCHAR(200) NOT NULL,
    avatar_name    VARCHAR(60)  NOT NULL,
    avatar_sex     VARCHAR(10)  NOT NULL,
    avatar_profile TEXT         NULL,
    avatar_power   TEXT         NULL,
    premise        TEXT         NOT NULL,
    -- The record keeper's current picture: place, time, the avatar's condition and belongings, goals, open threads.
    world_state    LONGTEXT     NULL,
    created_by     BIGINT       NULL,
    created_at     DATETIME(6)  NOT NULL,
    maintain_by    BIGINT       NULL,
    maintain_at    DATETIME(6)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_dt_story_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_story_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id)
) ENGINE = InnoDB;

CREATE TABLE dt_story_message (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    story_id     BIGINT      NOT NULL,
    seq          INT         NOT NULL,
    -- player or narrator
    role         VARCHAR(20) NOT NULL,
    -- story (part of the tale), command (a records panel such as /relations), ooc (an out-of-character answer)
    kind         VARCHAR(20) NOT NULL,
    content      LONGTEXT    NOT NULL,
    -- On narrator messages: the 3 suggested replies, as JSON.
    suggestions  TEXT        NULL,
    -- On player messages: the records as they were before this turn, as JSON, so the reply can be rewritten.
    state_before LONGTEXT    NULL,
    created_by   BIGINT      NULL,
    created_at   DATETIME(6) NOT NULL,
    maintain_by  BIGINT      NULL,
    maintain_at  DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_story_message_1 UNIQUE (story_id, seq),
    CONSTRAINT fk_dt_story_message_story_id FOREIGN KEY (story_id) REFERENCES dt_story (id),
    CONSTRAINT fk_dt_story_message_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_story_message_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id)
) ENGINE = InnoDB;

CREATE TABLE dt_story_character (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    story_id        BIGINT       NOT NULL,
    name            VARCHAR(100) NOT NULL,
    -- Role, looks, voice, wants, fears, habit, what they know and guess about the avatar.
    card            LONGTEXT     NOT NULL,
    relation_score  INT          NOT NULL,
    relation_label  VARCHAR(100) NULL,
    relation_reason TEXT         NULL,
    relation_wants  TEXT         NULL,
    whereabouts     VARCHAR(300) NULL,
    created_by      BIGINT       NULL,
    created_at      DATETIME(6)  NOT NULL,
    maintain_by     BIGINT       NULL,
    maintain_at     DATETIME(6)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_story_character_1 UNIQUE (story_id, name),
    CONSTRAINT fk_dt_story_character_story_id FOREIGN KEY (story_id) REFERENCES dt_story (id),
    CONSTRAINT fk_dt_story_character_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_story_character_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id)
) ENGINE = InnoDB;

CREATE TABLE dt_story_memory (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    story_id    BIGINT      NOT NULL,
    -- The message it was written after.
    seq         INT         NOT NULL,
    entry       TEXT        NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_dt_story_memory_story_id FOREIGN KEY (story_id) REFERENCES dt_story (id),
    CONSTRAINT fk_dt_story_memory_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_story_memory_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id)
) ENGINE = InnoDB;
