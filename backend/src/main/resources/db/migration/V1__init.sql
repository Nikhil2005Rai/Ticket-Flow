CREATE TABLE users (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  name          VARCHAR(100) NOT NULL,
  email         VARCHAR(255) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uq_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE workspaces (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  name        VARCHAR(100) NOT NULL,
  slug        VARCHAR(80)  NOT NULL,
  description VARCHAR(500) NULL,
  settings    JSON         NOT NULL DEFAULT (JSON_OBJECT()),
  created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uq_workspaces_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE workspace_members (
  id                 BIGINT      NOT NULL AUTO_INCREMENT,
  workspace_id       BIGINT      NOT NULL,
  user_id            BIGINT      NOT NULL,
  role               ENUM('OWNER','ADMIN','AGENT') NOT NULL,
  available          TINYINT(1)  NOT NULL DEFAULT 0,
  active             TINYINT(1)  NOT NULL DEFAULT 1,
  preferences        JSON        NOT NULL DEFAULT (JSON_OBJECT()),
  joined_at          DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  owner_workspace_id BIGINT GENERATED ALWAYS AS (IF(role = 'OWNER', workspace_id, NULL)) STORED,
  PRIMARY KEY (id),
  UNIQUE KEY uq_members_ws_user    (workspace_id, user_id),
  UNIQUE KEY uq_members_ws_id      (workspace_id, id),
  UNIQUE KEY uq_members_ws_id_user (workspace_id, id, user_id),
  UNIQUE KEY uq_members_one_owner  (owner_workspace_id),
  KEY ix_members_user (user_id, workspace_id),
  CONSTRAINT fk_members_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id),
  CONSTRAINT fk_members_user      FOREIGN KEY (user_id)      REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE workspace_invitations (
  id                   BIGINT      NOT NULL AUTO_INCREMENT,
  workspace_id         BIGINT      NOT NULL,
  invited_by_member_id BIGINT      NOT NULL,
  role                 ENUM('ADMIN','AGENT') NOT NULL,
  token_hash           CHAR(64)    NOT NULL,
  status               ENUM('PENDING','ACCEPTED','REVOKED') NOT NULL DEFAULT 'PENDING',
  expires_at           DATETIME(6) NOT NULL,
  accepted_at          DATETIME(6) NULL,
  created_at           DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uq_invitations_token (token_hash),
  KEY ix_invitations_ws (workspace_id, status),
  CONSTRAINT fk_inv_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id),
  CONSTRAINT fk_inv_inviter   FOREIGN KEY (workspace_id, invited_by_member_id)
    REFERENCES workspace_members (workspace_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE categories (
  id           BIGINT      NOT NULL AUTO_INCREMENT,
  workspace_id BIGINT      NOT NULL,
  name         VARCHAR(80) NOT NULL,
  color        VARCHAR(7)  NOT NULL DEFAULT '#64748b',
  description  VARCHAR(500) NULL,
  active       TINYINT(1)  NOT NULL DEFAULT 1,
  created_at   DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uq_categories_ws_name (workspace_id, name),   -- ci collation = case-insensitive
  UNIQUE KEY uq_categories_ws_id   (workspace_id, id),
  CONSTRAINT fk_categories_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE tickets (
  id                 BIGINT       NOT NULL AUTO_INCREMENT,
  workspace_id       BIGINT       NOT NULL,
  category_id        BIGINT       NOT NULL,
  creator_member_id  BIGINT       NOT NULL,
  assigned_member_id BIGINT       NULL,
  assigned_user_id   BIGINT       NULL,
  title              VARCHAR(150) NOT NULL,
  description        TEXT         NOT NULL,
  customer_name      VARCHAR(100) NOT NULL,
  customer_email     VARCHAR(255) NULL,
  priority           ENUM('LOW','MEDIUM','HIGH','CRITICAL') NOT NULL DEFAULT 'MEDIUM',
  status             ENUM('OPEN','ASSIGNED','ACCEPTED','IN_PROGRESS','ON_HOLD','RESOLVED','CLOSED') NOT NULL DEFAULT 'OPEN',
  due_at             DATETIME(6)  NULL,
  created_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  assigned_at        DATETIME(6)  NULL,
  accepted_at        DATETIME(6)  NULL,
  started_at         DATETIME(6)  NULL,
  resolved_at        DATETIME(6)  NULL,
  closed_at          DATETIME(6)  NULL,
  resolution_summary TEXT         NULL,
  -- partial-unique-index replacement: non-NULL only while the ticket occupies the agent
  active_user_id     BIGINT GENERATED ALWAYS AS (
      CASE WHEN status IN ('ASSIGNED','ACCEPTED','IN_PROGRESS','ON_HOLD') THEN assigned_user_id ELSE NULL END
  ) STORED,
  PRIMARY KEY (id),
  UNIQUE KEY uq_tickets_ws_id (workspace_id, id),
  UNIQUE KEY uq_tickets_one_active_per_user (active_user_id),
  KEY ix_tickets_ws_status_prio_created (workspace_id, status, priority, created_at),
  KEY ix_tickets_ws_category (workspace_id, category_id),
  KEY ix_tickets_assignee (assigned_member_id),
  CONSTRAINT ck_tickets_assignee_pair CHECK ((assigned_member_id IS NULL) = (assigned_user_id IS NULL)),
  CONSTRAINT ck_tickets_open_unassigned CHECK (status <> 'OPEN' OR assigned_member_id IS NULL),
  CONSTRAINT ck_tickets_active_assigned CHECK (
      status NOT IN ('ASSIGNED','ACCEPTED','IN_PROGRESS','ON_HOLD') OR assigned_member_id IS NOT NULL),
  CONSTRAINT fk_tickets_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id),
  CONSTRAINT fk_tickets_category  FOREIGN KEY (workspace_id, category_id)       REFERENCES categories (workspace_id, id),
  CONSTRAINT fk_tickets_creator   FOREIGN KEY (workspace_id, creator_member_id) REFERENCES workspace_members (workspace_id, id),
  CONSTRAINT fk_tickets_assignee  FOREIGN KEY (workspace_id, assigned_member_id, assigned_user_id)
    REFERENCES workspace_members (workspace_id, id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE ticket_events (
  id              BIGINT      NOT NULL AUTO_INCREMENT,
  workspace_id    BIGINT      NOT NULL,
  ticket_id       BIGINT      NOT NULL,
  actor_member_id BIGINT      NULL,
  event_type      ENUM('CREATED','UPDATED','ASSIGNED','ACCEPTED','DECLINED','STARTED','HELD','RESUMED',
                       'RESOLVED','CLOSED','REOPENED','UNASSIGNED','COMMENT_ADDED') NOT NULL,
  payload         JSON        NOT NULL DEFAULT (JSON_OBJECT()),
  created_at      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY ix_events_ticket (ticket_id, created_at, id),
  CONSTRAINT fk_events_ticket FOREIGN KEY (workspace_id, ticket_id)       REFERENCES tickets (workspace_id, id),
  CONSTRAINT fk_events_actor  FOREIGN KEY (workspace_id, actor_member_id) REFERENCES workspace_members (workspace_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
