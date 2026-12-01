-- Cultivation Life chat history: each line keeps the place it was said in, so every place's talks can be read again
ALTER TABLE dt_story_chat ADD COLUMN place VARCHAR(200) NULL;
CREATE INDEX idx_dt_story_chat_story_kept ON dt_story_chat (story_id, kept_seq);
