-- Apply to the existing application database.
CREATE TABLE IF NOT EXISTS sentence_corrections (
  id                BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id           BIGINT        NOT NULL,
  client_request_id CHAR(36)      NOT NULL,
  original_text     VARCHAR(500)  NOT NULL,
  corrected_text    VARCHAR(1000) NOT NULL,
  explanation       VARCHAR(1000) NOT NULL,
  source            VARCHAR(8)    NOT NULL,
  created_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_correction_request (user_id, client_request_id),
  KEY idx_correction_history (user_id, id),
  CONSTRAINT fk_correction_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
