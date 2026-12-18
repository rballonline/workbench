CREATE TABLE location (
    id   BIGINT       NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_location_name UNIQUE (name)
);

CREATE TABLE user_location (
    card_id     VARCHAR(100) NOT NULL,
    location_id BIGINT       NOT NULL,
    PRIMARY KEY (card_id, location_id),
    CONSTRAINT fk_user_location_user FOREIGN KEY (card_id) REFERENCES app_user (card_id) ON DELETE CASCADE,
    CONSTRAINT fk_user_location_location FOREIGN KEY (location_id) REFERENCES location (id) ON DELETE CASCADE
);

ALTER TABLE destinations
    ADD COLUMN location_id BIGINT NULL,
    ADD CONSTRAINT fk_destination_location FOREIGN KEY (location_id) REFERENCES location (id) ON DELETE SET NULL;

INSERT INTO location (id, name) VALUES (1, 'Europe'), (2, 'Asia'), (3, 'Americas');
INSERT INTO user_location (card_id, location_id) VALUES ('alice', 1), ('alice', 2), ('alice', 3), ('carol', 1);
