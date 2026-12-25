-- Word list and spaced review. Run in the current application database. Safe to run again.
CREATE TABLE IF NOT EXISTS vocabulary_words (
  id         BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id    BIGINT       NOT NULL,
  word       VARCHAR(64)  NOT NULL,
  meaning    VARCHAR(200) NOT NULL,
  example    VARCHAR(500) NULL,
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_vocabulary_word (user_id, word),
  CONSTRAINT fk_vocabulary_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- item_id points to sentence_corrections or vocabulary_words, depending on item_type.
CREATE TABLE IF NOT EXISTS review_cards (
  id               BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id          BIGINT      NOT NULL,
  item_type        VARCHAR(16) NOT NULL,
  item_id          BIGINT      NOT NULL,
  stability        DOUBLE      NULL,
  difficulty       DOUBLE      NULL,
  due_date         DATE        NOT NULL,
  last_review_date DATE        NULL,
  review_count     INT         NOT NULL DEFAULT 0,
  lapse_count      INT         NOT NULL DEFAULT 0,
  created_at       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_review_item (user_id, item_type, item_id),
  KEY idx_review_due (user_id, due_date),
  CONSTRAINT fk_review_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Learning history. It has no key to review_cards, so removing a card keeps past results.
CREATE TABLE IF NOT EXISTS review_logs (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id     BIGINT        NOT NULL,
  card_id     BIGINT        NOT NULL,
  item_type   VARCHAR(16)   NOT NULL,
  rating      VARCHAR(8)    NOT NULL,
  matched     BOOLEAN       NOT NULL,
  answer_text VARCHAR(1000) NOT NULL,
  review_date DATE          NOT NULL,
  created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_review_log_day (user_id, review_date),
  CONSTRAINT fk_review_log_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
