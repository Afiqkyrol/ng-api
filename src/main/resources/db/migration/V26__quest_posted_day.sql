-- The game day a job was posted, so one nobody takes comes down after a while.
ALTER TABLE dt_quest
    ADD COLUMN posted_day INT NULL;

-- Jobs already on offer count as posted today.
UPDATE dt_quest q JOIN dt_game g ON g.id = q.game_id
SET q.posted_day = g.game_day
WHERE q.status = 'available';
