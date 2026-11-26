-- Character LoRAs for consistent faces (the player, 2026-11-26): every woman in a new game gets one from the pool
-- (resources/story/character-loras.json) and keeps it; no two people in a story share one. Older games keep their faces.

ALTER TABLE dt_story ADD COLUMN lora_faces BIT(1) NOT NULL DEFAULT b'0';
ALTER TABLE dt_story_look ADD COLUMN lora_name VARCHAR(100) NULL;
