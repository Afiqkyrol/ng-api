-- Game schema (design doc 04, adapted to MySQL and the entity guidelines).
-- Every game table carries game_id, so a save slot can snapshot and restore a playthrough generically.
-- Foreign keys are added after all tables exist, because some tables reference each other.

CREATE TABLE dt_game (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    avatar_id BIGINT NULL,
    game_day INT NOT NULL,
    game_minute INT NOT NULL,
    turn_number INT NOT NULL,
    is_game_over BIT(1) NOT NULL,
    fame INT NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE dt_game_slot (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    slot_key VARCHAR(10) NOT NULL,
    turn_number INT NOT NULL,
    game_day INT NOT NULL,
    location_name VARCHAR(255) NULL,
    snapshot LONGTEXT NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_game_slot_1 UNIQUE (game_id, slot_key)
) ENGINE = InnoDB;

CREATE TABLE dt_story_thread (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    plan TEXT NULL,
    status VARCHAR(20) NOT NULL,
    started_turn INT NULL,
    updated_turn INT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE dt_location (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    type VARCHAR(50) NULL,
    parent_id BIGINT NULL,
    level_min INT NULL,
    level_max INT NULL,
    description TEXT NULL,
    has_teleport BIT(1) NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE dt_monster (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    level INT NOT NULL,
    rank_code VARCHAR(20) NOT NULL,
    xp INT NOT NULL,
    definition TEXT NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE dt_character (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    is_player BIT(1) NOT NULL,
    name VARCHAR(255) NOT NULL,
    sex VARCHAR(10) NULL,
    age INT NULL,
    blood_related_to_avatar BIT(1) NOT NULL,
    appearance TEXT NULL,
    likes TEXT NULL,
    dislikes TEXT NULL,
    personality VARCHAR(100) NULL,
    romance_attitude VARCHAR(20) NULL,
    occupation VARCHAR(255) NULL,
    location_id BIGINT NULL,
    status VARCHAR(20) NOT NULL,
    is_companion BIT(1) NOT NULL,
    scene_ally BIT(1) NOT NULL,
    level INT NOT NULL,
    xp INT NOT NULL,
    str_stat INT NOT NULL,
    dex_stat INT NOT NULL,
    vit_stat INT NOT NULL,
    int_stat INT NOT NULL,
    agi_stat INT NOT NULL,
    luk_stat INT NOT NULL,
    unspent_points INT NOT NULL,
    hp INT NOT NULL,
    mp INT NOT NULL,
    stamina INT NOT NULL,
    money_cp BIGINT NOT NULL,
    starting_skill VARCHAR(50) NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE dt_element_affinity (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    character_id BIGINT NOT NULL,
    element VARCHAR(20) NOT NULL,
    affinity INT NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_element_affinity_1 UNIQUE (character_id, element)
) ENGINE = InnoDB;

CREATE TABLE dt_status_effect (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    definition TEXT NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE dt_active_status (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    character_id BIGINT NOT NULL,
    status_effect_id BIGINT NOT NULL,
    turns_left INT NOT NULL,
    stacks INT NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_active_status_1 UNIQUE (character_id, status_effect_id)
) ENGINE = InnoDB;

CREATE TABLE dt_power (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    type VARCHAR(30) NOT NULL,
    elements VARCHAR(100) NULL,
    definition TEXT NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE dt_character_power (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    character_id BIGINT NOT NULL,
    power_id BIGINT NOT NULL,
    learned_from VARCHAR(30) NULL,
    learned_turn INT NULL,
    cooldown_left INT NOT NULL,
    uses_today INT NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_character_power_1 UNIQUE (character_id, power_id)
) ENGINE = InnoDB;

CREATE TABLE dt_item (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    type VARCHAR(30) NOT NULL,
    rarity VARCHAR(20) NOT NULL,
    price_cp BIGINT NOT NULL,
    definition TEXT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE dt_inventory (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    character_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    slot VARCHAR(20) NULL,
    durability INT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_inventory_1 UNIQUE (character_id, item_id)
) ENGINE = InnoDB;

CREATE TABLE dt_relationship (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    npc_id BIGINT NOT NULL,
    friendship INT NOT NULL,
    affection INT NULL,
    romance_status VARCHAR(20) NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_relationship_1 UNIQUE (game_id, npc_id)
) ENGINE = InnoDB;

CREATE TABLE dt_npc_relationship (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    npc_a_id BIGINT NOT NULL,
    npc_b_id BIGINT NOT NULL,
    friendship INT NOT NULL,
    affection INT NULL,
    label VARCHAR(100) NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_npc_relationship_1 UNIQUE (game_id, npc_a_id, npc_b_id)
) ENGINE = InnoDB;

CREATE TABLE dt_story_fact (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    turn_number INT NOT NULL,
    fact TEXT NOT NULL,
    tags VARCHAR(255) NULL,
    active BIT(1) NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE dt_npc_knowledge (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    npc_id BIGINT NOT NULL,
    fact_id BIGINT NOT NULL,
    learned_turn INT NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_npc_knowledge_1 UNIQUE (npc_id, fact_id)
) ENGINE = InnoDB;

CREATE TABLE dt_faction (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    type VARCHAR(50) NULL,
    description TEXT NULL,
    reputation INT NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE dt_quest (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    giver_id BIGINT NULL,
    location_id BIGINT NULL,
    rank_code VARCHAR(2) NOT NULL,
    objective TEXT NULL,
    reward TEXT NULL,
    deadline_day INT NULL,
    status VARCHAR(20) NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE dt_relationship_log (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    turn_number INT NOT NULL,
    subject_id BIGINT NULL,
    target_id BIGINT NULL,
    meter VARCHAR(20) NOT NULL,
    delta INT NOT NULL,
    reason TEXT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE dt_stat_log (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    turn_number INT NOT NULL,
    character_id BIGINT NULL,
    field_name VARCHAR(50) NOT NULL,
    delta BIGINT NOT NULL,
    reason TEXT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE dt_turn (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    turn_number INT NOT NULL,
    player_input TEXT NULL,
    engine_result LONGTEXT NULL,
    calculation LONGTEXT NULL,
    narration LONGTEXT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_turn_1 UNIQUE (game_id, turn_number)
) ENGINE = InnoDB;

CREATE TABLE dt_summary (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    up_to_turn INT NOT NULL,
    summary LONGTEXT NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE dt_flag (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    flag_key VARCHAR(100) NOT NULL,
    flag_value TEXT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_flag_1 UNIQUE (game_id, flag_key)
) ENGINE = InnoDB;

CREATE TABLE dt_encounter_enemy (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    game_id BIGINT NOT NULL,
    monster_id BIGINT NOT NULL,
    label VARCHAR(255) NOT NULL,
    hp INT NOT NULL,
    max_hp INT NOT NULL,
    active BIT(1) NOT NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

ALTER TABLE dt_game
    ADD CONSTRAINT fk_dt_game_avatar_id FOREIGN KEY (avatar_id) REFERENCES dt_character (id),
    ADD CONSTRAINT fk_dt_game_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_game_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_game_slot
    ADD CONSTRAINT fk_dt_game_slot_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_game_slot_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_game_slot_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_story_thread
    ADD CONSTRAINT fk_dt_story_thread_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_story_thread_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_story_thread_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_location
    ADD CONSTRAINT fk_dt_location_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_location_parent_id FOREIGN KEY (parent_id) REFERENCES dt_location (id),
    ADD CONSTRAINT fk_dt_location_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_location_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_monster
    ADD CONSTRAINT fk_dt_monster_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_monster_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_monster_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_character
    ADD CONSTRAINT fk_dt_character_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_character_location_id FOREIGN KEY (location_id) REFERENCES dt_location (id),
    ADD CONSTRAINT fk_dt_character_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_character_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_element_affinity
    ADD CONSTRAINT fk_dt_element_affinity_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_element_affinity_character_id FOREIGN KEY (character_id) REFERENCES dt_character (id),
    ADD CONSTRAINT fk_dt_element_affinity_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_element_affinity_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_status_effect
    ADD CONSTRAINT fk_dt_status_effect_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_status_effect_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_status_effect_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_active_status
    ADD CONSTRAINT fk_dt_active_status_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_active_status_character_id FOREIGN KEY (character_id) REFERENCES dt_character (id),
    ADD CONSTRAINT fk_dt_active_status_status_effect_id FOREIGN KEY (status_effect_id) REFERENCES dt_status_effect (id),
    ADD CONSTRAINT fk_dt_active_status_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_active_status_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_power
    ADD CONSTRAINT fk_dt_power_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_power_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_power_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_character_power
    ADD CONSTRAINT fk_dt_character_power_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_character_power_character_id FOREIGN KEY (character_id) REFERENCES dt_character (id),
    ADD CONSTRAINT fk_dt_character_power_power_id FOREIGN KEY (power_id) REFERENCES dt_power (id),
    ADD CONSTRAINT fk_dt_character_power_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_character_power_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_item
    ADD CONSTRAINT fk_dt_item_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_item_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_item_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_inventory
    ADD CONSTRAINT fk_dt_inventory_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_inventory_character_id FOREIGN KEY (character_id) REFERENCES dt_character (id),
    ADD CONSTRAINT fk_dt_inventory_item_id FOREIGN KEY (item_id) REFERENCES dt_item (id),
    ADD CONSTRAINT fk_dt_inventory_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_inventory_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_relationship
    ADD CONSTRAINT fk_dt_relationship_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_relationship_npc_id FOREIGN KEY (npc_id) REFERENCES dt_character (id),
    ADD CONSTRAINT fk_dt_relationship_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_relationship_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_npc_relationship
    ADD CONSTRAINT fk_dt_npc_relationship_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_npc_relationship_npc_a_id FOREIGN KEY (npc_a_id) REFERENCES dt_character (id),
    ADD CONSTRAINT fk_dt_npc_relationship_npc_b_id FOREIGN KEY (npc_b_id) REFERENCES dt_character (id),
    ADD CONSTRAINT fk_dt_npc_relationship_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_npc_relationship_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_story_fact
    ADD CONSTRAINT fk_dt_story_fact_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_story_fact_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_story_fact_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_npc_knowledge
    ADD CONSTRAINT fk_dt_npc_knowledge_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_npc_knowledge_npc_id FOREIGN KEY (npc_id) REFERENCES dt_character (id),
    ADD CONSTRAINT fk_dt_npc_knowledge_fact_id FOREIGN KEY (fact_id) REFERENCES dt_story_fact (id),
    ADD CONSTRAINT fk_dt_npc_knowledge_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_npc_knowledge_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_faction
    ADD CONSTRAINT fk_dt_faction_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_faction_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_faction_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_quest
    ADD CONSTRAINT fk_dt_quest_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_quest_giver_id FOREIGN KEY (giver_id) REFERENCES dt_character (id),
    ADD CONSTRAINT fk_dt_quest_location_id FOREIGN KEY (location_id) REFERENCES dt_location (id),
    ADD CONSTRAINT fk_dt_quest_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_quest_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_relationship_log
    ADD CONSTRAINT fk_dt_relationship_log_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_relationship_log_subject_id FOREIGN KEY (subject_id) REFERENCES dt_character (id),
    ADD CONSTRAINT fk_dt_relationship_log_target_id FOREIGN KEY (target_id) REFERENCES dt_character (id),
    ADD CONSTRAINT fk_dt_relationship_log_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_relationship_log_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_stat_log
    ADD CONSTRAINT fk_dt_stat_log_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_stat_log_character_id FOREIGN KEY (character_id) REFERENCES dt_character (id),
    ADD CONSTRAINT fk_dt_stat_log_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_stat_log_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_turn
    ADD CONSTRAINT fk_dt_turn_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_turn_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_turn_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_summary
    ADD CONSTRAINT fk_dt_summary_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_summary_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_summary_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_flag
    ADD CONSTRAINT fk_dt_flag_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_flag_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_flag_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE dt_encounter_enemy
    ADD CONSTRAINT fk_dt_encounter_enemy_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    ADD CONSTRAINT fk_dt_encounter_enemy_monster_id FOREIGN KEY (monster_id) REFERENCES dt_monster (id),
    ADD CONSTRAINT fk_dt_encounter_enemy_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_encounter_enemy_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);
