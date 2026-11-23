-- The story's world codex (2026-11-23): the creator's world split into sections (seq 0), and world entries the story and
-- the director add as it goes (places, groups, customs, lore), each with tags to be found by. The narrator gets the
-- sections every scene needs and the entries the scene touches, not the whole world text. Rewind deletes rows from the
-- turns it takes back.
CREATE TABLE dt_story_codex (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    story_id    BIGINT       NOT NULL,
    seq         INT          NOT NULL,
    entry       VARCHAR(150) NOT NULL,
    kind        VARCHAR(40)  NOT NULL,
    tags        VARCHAR(500) NULL,
    body        MEDIUMTEXT   NOT NULL,
    core        BIT(1)       NOT NULL DEFAULT b'0',
    position    INT          NOT NULL DEFAULT 0,
    source      VARCHAR(20)  NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_story_codex_story_seq (story_id, seq),
    CONSTRAINT fk_story_codex_story FOREIGN KEY (story_id) REFERENCES dt_story (id)
);
