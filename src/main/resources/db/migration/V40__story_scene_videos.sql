-- Short clips that animate a scene picture, made on request for one narrator reply. Like pictures, a reply that is
-- rewritten or rewound takes its clips with it. image_id is the picture the clip started from (kept even if that
-- picture is later replaced). prompt is what the video model was asked for.

CREATE TABLE dt_story_video (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    story_id     BIGINT       NOT NULL,
    message_id   BIGINT       NOT NULL,
    image_id     BIGINT       NULL,
    prompt       TEXT         NOT NULL,
    content_type VARCHAR(50)  NOT NULL,
    data         LONGBLOB     NOT NULL,
    created_at   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_dt_story_video_story (story_id),
    CONSTRAINT fk_dt_story_video_story FOREIGN KEY (story_id) REFERENCES dt_story (id) ON DELETE CASCADE,
    CONSTRAINT fk_dt_story_video_message FOREIGN KEY (message_id) REFERENCES dt_story_message (id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- Where the image model kept a picture, so a clip can start from it without uploading it again (null for test cards
-- and pictures made before this).
ALTER TABLE dt_story_image ADD COLUMN source_url VARCHAR(2048) NULL;
