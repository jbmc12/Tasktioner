-- =============================================================================
-- Tasktioner database (MariaDB 10.11+)
--
-- 1. Run the "Setup" block once as root:   mariadb -u root -p < docs/database.sql
-- 2. Start the backend: Hibernate (ddl-auto=update) finds these tables and keeps them.
--    If you skip step 2's tables, Hibernate creates equivalent ones from the entities.
-- =============================================================================

-- ---------------------------------------------------------------- Setup ------
CREATE DATABASE IF NOT EXISTS tasktioner
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'tasktioner'@'localhost' IDENTIFIED BY 'tasktioner';
GRANT ALL PRIVILEGES ON tasktioner.* TO 'tasktioner'@'localhost';
FLUSH PRIVILEGES;

USE tasktioner;

-- --------------------------------------------------------------- Tables ------
-- users 1 ── N categories      (each user has their own categories)
-- users 1 ── N tasks           (each user has their own tasks)
-- tasks N ── M categories      (through task_categories)

CREATE TABLE IF NOT EXISTS users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    username      VARCHAR(50)  NOT NULL,
    email         VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,              -- BCrypt hash, never the password
    avatar        VARCHAR(30)  NOT NULL DEFAULT 'fox',
    theme         VARCHAR(10)  NOT NULL DEFAULT 'SYSTEM',   -- SYSTEM | LIGHT | DARK
    font_size     VARCHAR(10)  NOT NULL DEFAULT 'MEDIUM',   -- SMALL | MEDIUM | LARGE
    created_at    DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT ck_users_theme CHECK (theme IN ('SYSTEM', 'LIGHT', 'DARK')),
    CONSTRAINT ck_users_font_size CHECK (font_size IN ('SMALL', 'MEDIUM', 'LARGE'))
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS categories (
    id       BIGINT      NOT NULL AUTO_INCREMENT,
    name     VARCHAR(40) NOT NULL,
    image    VARCHAR(30) NOT NULL,                     -- picture key: study, home, work...
    owner_id BIGINT      NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_categories_owner_name UNIQUE (owner_id, name),
    CONSTRAINT fk_categories_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS tasks (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    title       VARCHAR(120)  NOT NULL,
    description VARCHAR(1000) NULL,
    due_date    DATE          NULL,
    done        BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at  DATETIME(6)   NOT NULL,
    owner_id    BIGINT        NOT NULL,
    PRIMARY KEY (id),
    KEY idx_tasks_owner (owner_id),
    CONSTRAINT fk_tasks_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- Join table of the many-to-many relationship
CREATE TABLE IF NOT EXISTS task_categories (
    task_id     BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    PRIMARY KEY (task_id, category_id),
    CONSTRAINT fk_task_categories_task FOREIGN KEY (task_id) REFERENCES tasks (id) ON DELETE CASCADE,
    CONSTRAINT fk_task_categories_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- ----------------------------------------------------------- Example queries -
-- Tasks of user 1 with their categories (one row per task, categories joined by commas)
--   SELECT t.id, t.title, t.due_date, t.done,
--          GROUP_CONCAT(c.name ORDER BY c.name SEPARATOR ', ') AS categories
--   FROM tasks t
--   LEFT JOIN task_categories tc ON tc.task_id = t.id
--   LEFT JOIN categories c ON c.id = tc.category_id
--   WHERE t.owner_id = 1
--   GROUP BY t.id, t.title, t.due_date, t.done;
--
-- Overdue tasks: not done and due before today
--   SELECT id, title, due_date FROM tasks
--   WHERE owner_id = 1 AND done = FALSE AND due_date < CURDATE();
--
-- How many tasks each category has
--   SELECT c.name, COUNT(tc.task_id) AS task_count
--   FROM categories c LEFT JOIN task_categories tc ON tc.category_id = c.id
--   WHERE c.owner_id = 1 GROUP BY c.id, c.name;
