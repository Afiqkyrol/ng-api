-- The story's archive (2026-11-23): detailed records of what happened, written by the memory step each turn and never
-- merged or rolled up, so the retriever can bring back what matters to the moment, however long ago it was.
CREATE TABLE dt_story_archive (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    story_id    BIGINT       NOT NULL,
    seq         INT          NOT NULL,
    story_date  VARCHAR(40)  NULL,
    day_number  INT          NULL,
    summary     VARCHAR(600) NOT NULL,
    people      VARCHAR(500) NULL,
    places      VARCHAR(300) NULL,
    things      VARCHAR(300) NULL,
    words       VARCHAR(300) NULL,
    kind        VARCHAR(60)  NULL,
    importance  INT          NOT NULL DEFAULT 1,
    created_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_story_archive_story_seq (story_id, seq),
    CONSTRAINT fk_story_archive_story FOREIGN KEY (story_id) REFERENCES dt_story (id)
);
