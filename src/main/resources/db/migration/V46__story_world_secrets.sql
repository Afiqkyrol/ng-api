-- A story whose world is generated when the game starts (the player, 2026-11-24: "Her Only Disciple", a new world every
-- game): the generated world goes in premise, and what only the director may know (people's hidden aims, schemes) here.
ALTER TABLE dt_story ADD COLUMN world_secrets MEDIUMTEXT NULL;
