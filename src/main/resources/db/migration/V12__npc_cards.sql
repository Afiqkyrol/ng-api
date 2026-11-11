-- Character cards. Every column has a default, so saves made before this migration still restore.
ALTER TABLE dt_character
    ADD COLUMN card_tier VARCHAR(20) NOT NULL DEFAULT 'background',
    ADD COLUMN card_written BIT(1) NOT NULL DEFAULT b'1',
    ADD COLUMN voice TEXT NULL,
    ADD COLUMN want_text TEXT NULL,
    ADD COLUMN fear_text TEXT NULL,
    ADD COLUMN wont_do TEXT NULL,
    ADD COLUMN under_pressure TEXT NULL,
    ADD COLUMN when_losing TEXT NULL,
    ADD COLUMN breaks_when VARCHAR(20) NULL,
    ADD COLUMN losing_action VARCHAR(20) NULL,
    ADD COLUMN secret TEXT NULL,
    ADD COLUMN mood TEXT NULL,
    ADD COLUMN mood_tag VARCHAR(20) NULL,
    ADD COLUMN calls_avatar VARCHAR(255) NULL,
    ADD COLUMN offscreen_note TEXT NULL,
    ADD COLUMN in_scene BIT(1) NOT NULL DEFAULT b'0',
    ADD COLUMN scene_count INT NOT NULL DEFAULT 0,
    ADD COLUMN is_traveling BIT(1) NOT NULL DEFAULT b'0';

-- A nameless enemy has a template; a named one links to its character. morale_state: fighting, fled or surrendered.
ALTER TABLE dt_encounter_enemy
    ADD COLUMN template_code VARCHAR(40) NULL,
    ADD COLUMN morale_state VARCHAR(20) NOT NULL DEFAULT 'fighting',
    ADD COLUMN npc_id BIGINT NULL,
    ADD CONSTRAINT fk_dt_encounter_enemy_npc_id FOREIGN KEY (npc_id) REFERENCES dt_character (id);

-- Names people call the avatar, in their own words. A row exists only once the avatar has heard the name in a scene.
CREATE TABLE dt_title (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    said_by VARCHAR(255) NULL,
    place_name VARCHAR(255) NULL,
    game_day INT NOT NULL,
    turn_number INT NOT NULL,
    fearsome BIT(1) NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_title_1 UNIQUE (game_id, name),
    CONSTRAINT fk_dt_title_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    CONSTRAINT fk_dt_title_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_title_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id)
) ENGINE = InnoDB;
