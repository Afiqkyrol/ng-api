-- What each AI call used and cost, including calls in turns that were rolled back, because those are still billed.
-- game_id is NULL when a game failed to be created or has since been deleted. It isn't part of save snapshots.
CREATE TABLE dt_ai_usage (
    id                 BIGINT      NOT NULL AUTO_INCREMENT,
    game_id            BIGINT      NULL,
    turn_number        INT         NULL,
    role               VARCHAR(30) NOT NULL,
    model              VARCHAR(50) NOT NULL,
    input_tokens       BIGINT      NOT NULL,
    output_tokens      BIGINT      NOT NULL,
    cache_read_tokens  BIGINT      NOT NULL,
    cache_write_tokens BIGINT      NOT NULL,
    cost_micro_usd     BIGINT      NOT NULL,
    created_by         BIGINT      NULL,
    created_at         DATETIME(6) NOT NULL,
    maintain_by        BIGINT      NULL,
    maintain_at        DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_dt_ai_usage_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    CONSTRAINT fk_dt_ai_usage_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_ai_usage_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id)
) ENGINE = InnoDB;
