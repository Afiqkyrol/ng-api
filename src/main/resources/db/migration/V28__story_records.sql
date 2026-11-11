-- Free story mode: settings, character secrets, and records for factions, lore, places, reputation and the hidden plot arcs.

ALTER TABLE dt_story
    ADD COLUMN writing_style  VARCHAR(20) NULL,
    ADD COLUMN reply_length   VARCHAR(20) NULL,
    -- The creator's foundations for the world, which the narrator builds on.
    ADD COLUMN world_notes    TEXT        NULL,
    -- The message the plot arcs were last planned at.
    ADD COLUMN planned_at_seq INT         NULL;

-- Decided when a recurring character first appears, and hidden from the player until the story reveals it.
ALTER TABLE dt_story_character
    ADD COLUMN secret TEXT NULL;

CREATE TABLE dt_story_entry (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    story_id    BIGINT       NOT NULL,
    -- faction, lore, place, reputation or arc. Arcs are the narrator's hidden plan and are never shown to the player.
    kind        VARCHAR(20)  NOT NULL,
    name        VARCHAR(150) NOT NULL,
    body        LONGTEXT     NOT NULL,
    -- active or done
    status      VARCHAR(20)  NOT NULL,
    -- The message it was last changed at.
    updated_seq INT          NULL,
    created_by  BIGINT       NULL,
    created_at  DATETIME(6)  NOT NULL,
    maintain_by BIGINT       NULL,
    maintain_at DATETIME(6)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_story_entry_1 UNIQUE (story_id, kind, name),
    CONSTRAINT fk_dt_story_entry_story_id FOREIGN KEY (story_id) REFERENCES dt_story (id),
    CONSTRAINT fk_dt_story_entry_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_story_entry_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id)
) ENGINE = InnoDB;
