CREATE TABLE IF NOT EXISTS TB_ROLES (
    role_id     UUID         NOT NULL,
    role_name   VARCHAR(30)  NOT NULL,
    PRIMARY KEY (role_id),
    CONSTRAINT uk_roles_role_name UNIQUE (role_name)
);

CREATE TABLE IF NOT EXISTS TB_USERS (
    user_id          UUID         NOT NULL,
    username         VARCHAR(50)  NOT NULL,
    email            VARCHAR(50)  NOT NULL,
    password         VARCHAR(255) NOT NULL,
    full_name        VARCHAR(150) NOT NULL,
    user_status      VARCHAR(20)  NOT NULL,
    user_type        VARCHAR(20)  NOT NULL,
    creation_date    TIMESTAMP    NOT NULL,
    last_update_date TIMESTAMP    NOT NULL,
    PRIMARY KEY (user_id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email    UNIQUE (email)
);

CREATE TABLE IF NOT EXISTS TB_USERS_ROLES (
    user_id UUID NOT NULL,
    role_id UUID NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_users_roles_user FOREIGN KEY (user_id) REFERENCES TB_USERS (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_users_roles_role FOREIGN KEY (role_id) REFERENCES TB_ROLES (role_id)
);
