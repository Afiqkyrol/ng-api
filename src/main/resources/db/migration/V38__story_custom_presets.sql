-- Ready-made stories the player wrote with the story writer. content is the whole story as JSON (world, cast, opening,
-- starting memories, motives and secrets). A deleted one is only hidden: stories already played from it keep working.

CREATE TABLE dt_story_preset (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    title       VARCHAR(150) NOT NULL,
    -- what the player asked for, so the writer can write it again
    idea        TEXT         NULL,
    content     LONGTEXT     NOT NULL,
    deleted     BIT(1)       NOT NULL DEFAULT b'0',
    created_by  BIGINT       NULL,
    created_at  DATETIME(6)  NOT NULL,
    maintain_by BIGINT       NULL,
    maintain_at DATETIME(6)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_dt_story_preset_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_story_preset_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id)
) ENGINE = InnoDB;
