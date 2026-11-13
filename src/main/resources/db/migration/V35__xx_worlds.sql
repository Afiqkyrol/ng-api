-- Xianxia game, milestone 2 (docs/games/xianxia/16-save-and-data.md): worlds, lives and the scene log.
-- A world is one save; its lives are its history. JSON columns are stored as LONGTEXT, as in the ng tables.

CREATE TABLE dt_xx_world (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL,
    name         VARCHAR(100) NOT NULL,
    seed         BIGINT       NOT NULL,
    -- Days since the world began (Year 3,012 of the Decline, 20-setting-and-tone.md).
    day          INT          NOT NULL,
    -- Region controllers, schedules, world flags, the pending starting options, the roll counter.
    state_json   LONGTEXT     NOT NULL,
    content_ver  VARCHAR(20)  NOT NULL,
    created_by   BIGINT       NULL,
    created_at   DATETIME(6)  NOT NULL,
    maintain_by  BIGINT       NULL,
    maintain_at  DATETIME(6)  NULL,
    PRIMARY KEY (id),
    KEY idx_dt_xx_world_user_id (user_id),
    CONSTRAINT fk_dt_xx_world_user_id FOREIGN KEY (user_id) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_xx_world_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_xx_world_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id)
) ENGINE = InnoDB;

CREATE TABLE dt_xx_life (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    world_id       BIGINT      NOT NULL,
    -- 1st life, 2nd life...
    number         INT         NOT NULL,
    -- ALIVE, DEAD, ASCENDED
    status         VARCHAR(20) NOT NULL,
    born_day       INT         NOT NULL,
    died_day       INT         NULL,
    -- OLD_AGE, DEATH_FIGHT, ASCENSION
    cause          VARCHAR(50) NULL,
    -- The character sheet (games/xianxia/world/life/CharacterSheet).
    character_json LONGTEXT    NOT NULL,
    merit          INT         NOT NULL,
    created_by     BIGINT      NULL,
    created_at     DATETIME(6) NOT NULL,
    maintain_by    BIGINT      NULL,
    maintain_at    DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_xx_life_1 UNIQUE (world_id, number),
    CONSTRAINT fk_dt_xx_life_world_id FOREIGN KEY (world_id) REFERENCES dt_xx_world (id),
    CONSTRAINT fk_dt_xx_life_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_xx_life_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id)
) ENGINE = InnoDB;

CREATE TABLE dt_xx_scene (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    life_id      BIGINT      NOT NULL,
    day          INT         NOT NULL,
    -- BIRTH, MEDITATE, BREAKTHROUGH, REST, FOCUS, BRANCH, DEATH...
    kind         VARCHAR(20) NOT NULL,
    -- The engine's result, as JSON.
    result_json  LONGTEXT    NOT NULL,
    -- The narration, or the plain text.
    text         TEXT        NOT NULL,
    narrated     BOOLEAN     NOT NULL,
    created_by   BIGINT      NULL,
    created_at   DATETIME(6) NOT NULL,
    maintain_by  BIGINT      NULL,
    maintain_at  DATETIME(6) NULL,
    PRIMARY KEY (id),
    KEY idx_dt_xx_scene_life_day (life_id, day),
    CONSTRAINT fk_dt_xx_scene_life_id FOREIGN KEY (life_id) REFERENCES dt_xx_life (id),
    CONSTRAINT fk_dt_xx_scene_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_xx_scene_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id)
) ENGINE = InnoDB;
