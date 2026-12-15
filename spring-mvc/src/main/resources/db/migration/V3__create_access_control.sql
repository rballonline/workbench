CREATE TABLE app_user (
    card_id VARCHAR(100) NOT NULL,
    name    VARCHAR(255) NOT NULL,
    PRIMARY KEY (card_id)
);

CREATE TABLE app_role (
    name VARCHAR(50) NOT NULL,
    PRIMARY KEY (name)
);

CREATE TABLE role_permission (
    role_name  VARCHAR(50)  NOT NULL,
    permission VARCHAR(100) NOT NULL,
    PRIMARY KEY (role_name, permission),
    CONSTRAINT fk_role_permission_role FOREIGN KEY (role_name) REFERENCES app_role (name) ON DELETE CASCADE
);

CREATE TABLE user_role (
    card_id   VARCHAR(100) NOT NULL,
    role_name VARCHAR(50)  NOT NULL,
    PRIMARY KEY (card_id, role_name),
    CONSTRAINT fk_user_role_user FOREIGN KEY (card_id) REFERENCES app_user (card_id) ON DELETE CASCADE,
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_name) REFERENCES app_role (name) ON DELETE CASCADE
);

INSERT INTO app_user (card_id, name) VALUES ('alice', 'Alice Admin'), ('bob', 'Bob Viewer'), ('carol', 'Carol Editor');
INSERT INTO app_role (name) VALUES ('ADMIN'), ('EDITOR'), ('VIEWER');
INSERT INTO role_permission (role_name, permission) VALUES
    ('ADMIN', 'DESTINATION_READ'), ('ADMIN', 'DESTINATION_WRITE'), ('ADMIN', 'DESTINATION_DELETE'), ('ADMIN', 'PERMISSIONS_MANAGE'),
    ('EDITOR', 'DESTINATION_READ'), ('EDITOR', 'DESTINATION_WRITE'),
    ('VIEWER', 'DESTINATION_READ');
INSERT INTO user_role (card_id, role_name) VALUES ('alice', 'ADMIN'), ('bob', 'VIEWER'), ('carol', 'EDITOR');
