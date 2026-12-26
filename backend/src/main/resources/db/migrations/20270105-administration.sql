-- What administrators did, settings that can be changed while the system runs, notices for everyone, and texts of the
-- level test that can be stopped like single questions.
-- Run in the current application database. Safe to run again.
CREATE TABLE IF NOT EXISTS admin_logs (
  id         BIGINT PRIMARY KEY AUTO_INCREMENT,
  admin_id   BIGINT       NOT NULL,
  action     VARCHAR(32)  NOT NULL,
  target     VARCHAR(200) NOT NULL,
  detail     VARCHAR(500) NULL,
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_admin_log_user FOREIGN KEY (admin_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS system_settings (
  name          VARCHAR(32)  PRIMARY KEY,
  setting_value VARCHAR(100) NOT NULL,
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS notices (
  id         BIGINT PRIMARY KEY AUTO_INCREMENT,
  title      VARCHAR(40) NOT NULL,
  body       TEXT        NOT NULL,
  pinned     BOOLEAN     NOT NULL DEFAULT FALSE,
  starts_at  DATETIME    NOT NULL,
  ends_at    DATETIME    NULL,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS notice_reads (
  notice_id BIGINT   NOT NULL,
  user_id   BIGINT   NOT NULL,
  read_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (notice_id, user_id),
  CONSTRAINT fk_notice_read_notice FOREIGN KEY (notice_id) REFERENCES notices(id),
  CONSTRAINT fk_notice_read_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET @change = IF((SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'level_passages' AND column_name = 'active') = 0,
  'ALTER TABLE level_passages ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE AFTER body', 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;
