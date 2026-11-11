-- How long each AI call took, and how long the whole request took. NULL for calls made before this existed.
ALTER TABLE dt_ai_usage
    ADD COLUMN duration_ms BIGINT NULL,
    ADD COLUMN request_ms BIGINT NULL;
