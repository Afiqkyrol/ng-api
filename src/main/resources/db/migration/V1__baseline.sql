-- Initial schema, matching the JPA entities in com.cerouno.ng_api.entity.
-- The tables reference each other, so foreign keys are added after all three exist.

CREATE TABLE dt_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    email       VARCHAR(255) NOT NULL,
    password    VARCHAR(255) NOT NULL,
    username    VARCHAR(255) NOT NULL,
    role_id     BIGINT       NOT NULL,
    status_id   BIGINT       NULL,
    created_by  BIGINT       NULL,
    created_at  DATETIME(6)  NOT NULL,
    maintain_by BIGINT       NULL,
    maintain_at DATETIME(6)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_dt_user_email UNIQUE (email)
) ENGINE = InnoDB;

CREATE TABLE lt_role (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    role        VARCHAR(50) NULL,
    description TEXT        NULL,
    status      BIT(1)      NULL,
    created_by  BIGINT      NULL,
    created_at  DATETIME(6) NOT NULL,
    maintain_by BIGINT      NULL,
    maintain_at DATETIME(6) NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE lt_general_status (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    code        VARCHAR(255) NOT NULL,
    description VARCHAR(255) NOT NULL,
    active      BIT(1)       NOT NULL,
    created_by  BIGINT       NULL,
    created_at  DATETIME(6)  NOT NULL,
    maintain_by BIGINT       NULL,
    maintain_at DATETIME(6)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_lt_general_status_code UNIQUE (code)
) ENGINE = InnoDB;

ALTER TABLE dt_user
    ADD CONSTRAINT fk_dt_user_role FOREIGN KEY (role_id) REFERENCES lt_role (id),
    ADD CONSTRAINT fk_dt_user_status FOREIGN KEY (status_id) REFERENCES lt_general_status (id),
    ADD CONSTRAINT fk_dt_user_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_dt_user_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE lt_role
    ADD CONSTRAINT fk_lt_role_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_lt_role_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);

ALTER TABLE lt_general_status
    ADD CONSTRAINT fk_lt_general_status_created_by FOREIGN KEY (created_by) REFERENCES dt_user (id),
    ADD CONSTRAINT fk_lt_general_status_maintain_by FOREIGN KEY (maintain_by) REFERENCES dt_user (id);
