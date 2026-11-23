-- /askai can mark an archive record wrong (2026-11-23). retracted_seq is the message seq of the /askai turn that did it,
-- so rewinding that turn brings the record back.
ALTER TABLE dt_story_archive ADD COLUMN retracted_seq INT NULL;
