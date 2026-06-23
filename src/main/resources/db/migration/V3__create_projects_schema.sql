CREATE TABLE IF NOT EXISTS TB_PROJECTS (
    project_id       UUID         NOT NULL,
    name             VARCHAR(100) NOT NULL,
    description      TEXT,
    owner_id         UUID         NOT NULL,
    creation_date    TIMESTAMP    NOT NULL,
    last_update_date TIMESTAMP    NOT NULL,
    PRIMARY KEY (project_id),
    CONSTRAINT fk_projects_owner FOREIGN KEY (owner_id) REFERENCES TB_USERS (user_id)
);

CREATE TABLE IF NOT EXISTS TB_PROJECT_MEMBERS (
    project_id UUID        NOT NULL,
    user_id    UUID        NOT NULL,
    role       VARCHAR(10) NOT NULL,
    PRIMARY KEY (project_id, user_id),
    CONSTRAINT fk_project_members_project FOREIGN KEY (project_id) REFERENCES TB_PROJECTS  (project_id) ON DELETE CASCADE,
    CONSTRAINT fk_project_members_user    FOREIGN KEY (user_id)    REFERENCES TB_USERS     (user_id)    ON DELETE CASCADE
);
