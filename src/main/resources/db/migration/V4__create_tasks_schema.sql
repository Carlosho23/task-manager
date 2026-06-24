CREATE TABLE IF NOT EXISTS TB_TASKS (
    task_id          UUID         NOT NULL,
    title            VARCHAR(100) NOT NULL,
    description      TEXT,
    status           VARCHAR(20)  NOT NULL,
    priority         VARCHAR(10)  NOT NULL,
    due_date         TIMESTAMP,
    project_id       UUID         NOT NULL,
    assignee_id      UUID,
    created_by_id    UUID         NOT NULL,
    creation_date    TIMESTAMP    NOT NULL,
    last_update_date TIMESTAMP    NOT NULL,
    PRIMARY KEY (task_id),
    CONSTRAINT fk_tasks_project    FOREIGN KEY (project_id)    REFERENCES TB_PROJECTS (project_id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks_assignee   FOREIGN KEY (assignee_id)   REFERENCES TB_USERS    (user_id),
    CONSTRAINT fk_tasks_created_by FOREIGN KEY (created_by_id) REFERENCES TB_USERS    (user_id)
);

CREATE INDEX IF NOT EXISTS idx_tasks_project_status   ON TB_TASKS (project_id, status);
CREATE INDEX IF NOT EXISTS idx_tasks_project_priority ON TB_TASKS (project_id, priority);
CREATE INDEX IF NOT EXISTS idx_tasks_assignee         ON TB_TASKS (assignee_id);

CREATE TABLE IF NOT EXISTS TB_TASK_HISTORY (
    history_id   UUID        NOT NULL,
    task_id      UUID        NOT NULL,
    changed_by   UUID        NOT NULL,
    changed_at   TIMESTAMP   NOT NULL,
    field_name   VARCHAR(50) NOT NULL,
    old_value    TEXT,
    new_value    TEXT,
    PRIMARY KEY (history_id),
    CONSTRAINT fk_task_history_task       FOREIGN KEY (task_id)    REFERENCES TB_TASKS (task_id) ON DELETE CASCADE,
    CONSTRAINT fk_task_history_changed_by FOREIGN KEY (changed_by) REFERENCES TB_USERS (user_id)
);
