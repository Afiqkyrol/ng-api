-- The avatar's rank in the Adventurers' Guild. NULL until they register, and it starts at F however strong they are.
ALTER TABLE dt_game
    ADD COLUMN guild_rank VARCHAR(2) NULL;

-- A job the Guild posts, which only members can take, as against a private request from someone.
ALTER TABLE dt_quest
    ADD COLUMN guild BIT(1) NOT NULL DEFAULT b'0';
