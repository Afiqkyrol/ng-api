-- Things paid for by time, such as an inn room. A booking runs until the morning of end_day.
CREATE TABLE dt_booking (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    game_id     BIGINT       NOT NULL,
    label       VARCHAR(255) NOT NULL,
    location_id BIGINT       NULL,
    start_day   INT          NOT NULL,
    end_day     INT          NOT NULL,
    created_by  BIGINT       NULL,
    created_at  DATETIME(6)  NOT NULL,
    maintain_by BIGINT       NULL,
    maintain_at DATETIME(6)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_dt_booking_game_id FOREIGN KEY (game_id) REFERENCES dt_game (id),
    CONSTRAINT fk_dt_booking_location_id FOREIGN KEY (location_id) REFERENCES dt_location (id),
    CONSTRAINT fk_dt_booking_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    CONSTRAINT fk_dt_booking_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id)
) ENGINE = InnoDB;
