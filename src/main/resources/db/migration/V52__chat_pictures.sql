-- Cultivation Life chat (the player, 30 Nov): a picture or a clip of a line said in his space, as for a story reply.
-- A picture or clip now belongs to a story reply (message_id) or to a chat line (chat_id); deleting either takes it.
ALTER TABLE dt_story_image MODIFY message_id BIGINT NULL;
ALTER TABLE dt_story_image ADD COLUMN chat_id BIGINT NULL;
ALTER TABLE dt_story_image ADD CONSTRAINT fk_dt_story_image_chat FOREIGN KEY (chat_id) REFERENCES dt_story_chat (id) ON DELETE CASCADE;
ALTER TABLE dt_story_video MODIFY message_id BIGINT NULL;
ALTER TABLE dt_story_video ADD COLUMN chat_id BIGINT NULL;
ALTER TABLE dt_story_video ADD CONSTRAINT fk_dt_story_video_chat FOREIGN KEY (chat_id) REFERENCES dt_story_chat (id) ON DELETE CASCADE;
