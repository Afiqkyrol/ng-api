-- Cultivation Life chat (docs/games/cultivation/01-design.md §10): what is said in his personal space, by thread.
-- thread: "group" (everyone in the space) or "p:<card ids>" (a private talk with those people).
-- seq: the story's last message when it was said, so a rewind takes it back; kept_seq: the turn whose memory step saved it
-- (his /leave), so a rewind of that turn makes it unsaved again.
CREATE TABLE dt_story_chat (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    story_id    BIGINT       NOT NULL,
    thread      VARCHAR(100) NOT NULL,
    speaker     VARCHAR(150) NOT NULL,
    card_id     BIGINT       NULL,
    content     LONGTEXT     NOT NULL,
    day         INT          NULL,
    minute      INT          NULL,
    seq         INT          NOT NULL,
    kept_seq    INT          NULL,
    created_by  BIGINT       NULL,
    created_at  DATETIME(6)  NOT NULL,
    maintain_by BIGINT       NULL,
    maintain_at DATETIME(6)  NULL,
    PRIMARY KEY (id),
    KEY idx_dt_story_chat_story_id (story_id, id),
    CONSTRAINT fk_dt_story_chat_story_id FOREIGN KEY (story_id) REFERENCES dt_story (id),
    CONSTRAINT fk_dt_story_chat_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_story_chat_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id)
) ENGINE = InnoDB;
