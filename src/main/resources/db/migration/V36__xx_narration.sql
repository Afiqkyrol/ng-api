-- Xianxia milestone 7: the narrator (docs/games/xianxia/13-events-and-narrator.md, 16-save-and-data.md).

-- A scene's narration, when the narrator has written one. The plain text in `text` stays, as the fallback.
ALTER TABLE dt_xx_scene
    ADD COLUMN narration TEXT NULL AFTER text;

-- What each narrator call used. Rows outlive a deleted world, so costs stay counted.
CREATE TABLE dt_xx_ai_usage (
    id                 BIGINT      NOT NULL AUTO_INCREMENT,
    world_id           BIGINT      NULL,
    scene_id           BIGINT      NULL,
    role               VARCHAR(30) NOT NULL,
    model              VARCHAR(50) NOT NULL,
    input_tokens       BIGINT      NOT NULL,
    output_tokens      BIGINT      NOT NULL,
    cache_read_tokens  BIGINT      NOT NULL,
    cache_write_tokens BIGINT      NOT NULL,
    cost_micro_usd     BIGINT      NOT NULL,
    duration_ms        BIGINT      NULL,
    created_by         BIGINT      NULL,
    created_at         DATETIME(6) NOT NULL,
    maintain_by        BIGINT      NULL,
    maintain_at        DATETIME(6) NULL,
    PRIMARY KEY (id),
    KEY idx_dt_xx_ai_usage_world (world_id),
    CONSTRAINT fk_dt_xx_ai_usage_world_id FOREIGN KEY (world_id) REFERENCES dt_xx_world (id) ON DELETE SET NULL,
    CONSTRAINT fk_dt_xx_ai_usage_scene_id FOREIGN KEY (scene_id) REFERENCES dt_xx_scene (id) ON DELETE SET NULL,
    CONSTRAINT fk_dt_xx_ai_usage_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_xx_ai_usage_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id)
) ENGINE = InnoDB;
