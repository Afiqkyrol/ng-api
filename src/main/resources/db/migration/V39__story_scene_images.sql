-- Pictures of a story scene, made on request for one narrator reply. A reply that is rewritten or rewound takes its
-- pictures with it. prompt is what the image model was asked for, kept to judge and tune the pictures.

CREATE TABLE dt_story_image (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    story_id     BIGINT       NOT NULL,
    message_id   BIGINT       NOT NULL,
    prompt       TEXT         NOT NULL,
    content_type VARCHAR(50)  NOT NULL,
    data         LONGBLOB     NOT NULL,
    created_at   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_dt_story_image_story (story_id),
    CONSTRAINT fk_dt_story_image_story FOREIGN KEY (story_id) REFERENCES dt_story (id) ON DELETE CASCADE,
    CONSTRAINT fk_dt_story_image_message FOREIGN KEY (message_id) REFERENCES dt_story_message (id) ON DELETE CASCADE
) ENGINE = InnoDB;
