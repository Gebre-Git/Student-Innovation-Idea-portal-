-- Student Innovation Idea Portal: database schema
-- Tables are ordered so every referenced table is created first.

CREATE TABLE IF NOT EXISTS categories (
                                          category_id   INTEGER PRIMARY KEY AUTOINCREMENT,
                                          category_name VARCHAR(50) NOT NULL UNIQUE COLLATE NOCASE
    );

INSERT OR IGNORE INTO categories (category_name) VALUES
    ('Technology & Software'),
    ('Education'),
    ('Healthcare'),
    ('Agriculture'),
    ('Environment'),
    ('Business & Entrepreneurship'),
    ('Engineering'),
    ('Social Innovation');

CREATE TABLE IF NOT EXISTS users (
                                     user_id       INTEGER PRIMARY KEY AUTOINCREMENT,
                                     full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(10)  NOT NULL CHECK (role IN ('STUDENT', 'ADMIN', 'HELPER')),
    bio           TEXT         NOT NULL DEFAULT '',
    department    VARCHAR(100) NOT NULL DEFAULT 'Other',
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE TABLE IF NOT EXISTS ideas (
                                     idea_id              INTEGER PRIMARY KEY AUTOINCREMENT,
                                     title                VARCHAR(200) NOT NULL,
    description          TEXT         NOT NULL,
    category_id          INTEGER      NOT NULL REFERENCES categories(category_id),
    submitted_by_user_id INTEGER      NOT NULL REFERENCES users(user_id),
    helper_id            INTEGER      REFERENCES users(user_id),
    reviewed_by_admin_id INTEGER      REFERENCES users(user_id),
    status               VARCHAR(20)  NOT NULL DEFAULT 'SUBMITTED'
    CHECK (status IN ('SUBMITTED', 'UNDER_REVIEW', 'APPROVED', 'REJECTED')),
    created_at           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE TABLE IF NOT EXISTS idea_members (
                                            idea_id   INTEGER     NOT NULL REFERENCES ideas(idea_id),
    user_id   INTEGER     NOT NULL REFERENCES users(user_id),
    team_role VARCHAR(50),
    joined_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (idea_id, user_id)
    );

CREATE TABLE IF NOT EXISTS team_join_requests (
                                                  idea_id      INTEGER     NOT NULL REFERENCES ideas(idea_id),
    user_id      INTEGER     NOT NULL REFERENCES users(user_id),
    status       VARCHAR(10) NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    requested_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decided_at   TIMESTAMP,
    PRIMARY KEY (idea_id, user_id)
    );

CREATE TABLE IF NOT EXISTS comments (
                                        comment_id   INTEGER PRIMARY KEY AUTOINCREMENT,
                                        idea_id      INTEGER   NOT NULL REFERENCES ideas(idea_id),
    admin_id     INTEGER   NOT NULL REFERENCES users(user_id),
    comment_text TEXT      NOT NULL,
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE TABLE IF NOT EXISTS team_discussion_messages (
                                                        message_id     INTEGER PRIMARY KEY AUTOINCREMENT,
    idea_id        INTEGER   NOT NULL REFERENCES ideas(idea_id),
    author_user_id INTEGER   NOT NULL REFERENCES users(user_id),
    message_text   TEXT      NOT NULL CHECK (length(trim(message_text)) > 0 AND length(message_text) <= 4000),
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE TABLE IF NOT EXISTS team_milestones (
                                               milestone_id INTEGER PRIMARY KEY AUTOINCREMENT,
    idea_id      INTEGER NOT NULL REFERENCES ideas(idea_id),
    title        VARCHAR(200) NOT NULL CHECK (length(trim(title)) > 0),
    goal         TEXT NOT NULL CHECK (length(trim(goal)) > 0),
    due_date     TEXT NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'PLANNED'
                 CHECK (status IN ('PLANNED', 'IN_PROGRESS', 'DONE')),
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE TABLE IF NOT EXISTS team_action_items (
                                                 action_item_id INTEGER PRIMARY KEY AUTOINCREMENT,
    milestone_id   INTEGER NOT NULL REFERENCES team_milestones(milestone_id),
    title          VARCHAR(200) NOT NULL CHECK (length(trim(title)) > 0),
    details        TEXT NOT NULL DEFAULT '',
    owner_user_id  INTEGER NOT NULL REFERENCES users(user_id),
    due_date       TEXT NOT NULL,
    status         VARCHAR(20) NOT NULL DEFAULT 'TODO'
                   CHECK (status IN ('TODO', 'IN_PROGRESS', 'DONE')),
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE TABLE IF NOT EXISTS status_history (
                                              history_id INTEGER PRIMARY KEY AUTOINCREMENT,
                                              idea_id    INTEGER     NOT NULL REFERENCES ideas(idea_id),
    old_status VARCHAR(20) CHECK (old_status IN ('SUBMITTED', 'UNDER_REVIEW', 'APPROVED', 'REJECTED')),
    new_status VARCHAR(20) NOT NULL CHECK (new_status IN ('SUBMITTED', 'UNDER_REVIEW', 'APPROVED', 'REJECTED')),
    admin_id   INTEGER     REFERENCES users(user_id),
    changed_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
    );