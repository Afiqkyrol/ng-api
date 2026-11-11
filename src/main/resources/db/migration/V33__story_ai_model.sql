-- The Gemini model a story runs on (NULL: the default). If it runs out of free quota, the other model writes instead.
ALTER TABLE dt_story
    ADD COLUMN ai_model VARCHAR(60) NULL;
