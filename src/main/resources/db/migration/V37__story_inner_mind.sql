-- The avatar's inner mind: questions the player asks their own character, and the character's answers from what they know.
-- Kept per story, apart from the story itself: it never moves the story or changes its memory.

CREATE TABLE dt_story_thought (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    story_id    BIGINT      NOT NULL,
    -- player (the question) or avatar (the character's answer)
    role        VARCHAR(20) NOT NULL,
    content     LONGTEXT    NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    KEY idx_dt_story_thought_story_id (story_id, id),
    CONSTRAINT fk_dt_story_thought_story_id FOREIGN KEY (story_id) REFERENCES dt_story (id),
    CONSTRAINT fk_dt_story_thought_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_story_thought_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id)
) ENGINE = InnoDB;
