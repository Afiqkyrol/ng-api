-- A story run by the AI and the database only (the player, 2026-11-24): no code game rules (counts, spins, breakthrough
-- guards, time, growth, notes); the AI keeps the world's rules and the sheet, and /askai fixes what goes wrong. Set from
-- the preset when the game starts; existing games keep the code rules.
ALTER TABLE dt_story ADD COLUMN ai_only BIT(1) NOT NULL DEFAULT b'0';
