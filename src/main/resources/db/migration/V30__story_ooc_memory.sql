-- Story mode keeps its memory the way ooc.ai does: Long-term (titled scene summaries), Temporary (Recent Talk and Next
-- Steps), Relationships (one line per character) and a one-sentence Goal. Long-term and temporary entries live here; a
-- relationship is a dt_story_entry of kind 'relationship' and the goal is one of kind 'goal'.

ALTER TABLE dt_story_memory
    ADD COLUMN kind VARCHAR(20) NOT NULL DEFAULT 'long',
    ADD COLUMN title VARCHAR(150) NULL;
