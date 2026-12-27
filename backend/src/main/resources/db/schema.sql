# V1 core schema
# Run manually against MySQL before starting the app.

CREATE DATABASE IF NOT EXISTS ai_english_learning
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE ai_english_learning;

CREATE TABLE IF NOT EXISTS users (
  id            BIGINT PRIMARY KEY AUTO_INCREMENT,
  username      VARCHAR(64)  NOT NULL UNIQUE,
  email         VARCHAR(128) NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  role          VARCHAR(32)  NOT NULL DEFAULT 'learner',
  status        VARCHAR(32)  NOT NULL DEFAULT 'active',
  stamp         VARCHAR(16)  NOT NULL DEFAULT 'sail',
  daily_turns   INT          NOT NULL DEFAULT 10,
  daily_reviews INT          NOT NULL DEFAULT 15,
  -- whether the introduction has been shown, and the difficulty chosen there
  toured        BOOLEAN      NOT NULL DEFAULT FALSE,
  start_level   VARCHAR(2)   NULL,
  token_version INT          NOT NULL DEFAULT 0,
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS scenarios (
  id                 BIGINT PRIMARY KEY AUTO_INCREMENT,
  code               VARCHAR(64)  NOT NULL UNIQUE,
  title              VARCHAR(128) NOT NULL,
  summary            VARCHAR(512) NOT NULL,
  difficulty         VARCHAR(32)  NOT NULL,
  topic              VARCHAR(64)  NOT NULL,
  place              VARCHAR(16)  NOT NULL DEFAULT 'house',
  -- picture behind the conversation; NULL for the one that belongs to the building
  room               VARCHAR(16)  NULL,
  -- grammar, words or tone: what the scenario trains most; NULL when nobody has decided
  focus              VARCHAR(8)   NULL,
  publish_status     VARCHAR(32)  NOT NULL DEFAULT 'draft',
  current_version_id BIGINT       NULL,
  created_by         BIGINT       NULL,
  -- a learner who wrote it for themselves, from this one sentence; NULL for the scenarios everybody shares
  owner_id           BIGINT       NULL,
  idea               VARCHAR(200) NULL,
  created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_scenario_owner FOREIGN KEY (owner_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS scenario_versions (
  id                     BIGINT PRIMARY KEY AUTO_INCREMENT,
  scenario_id            BIGINT       NOT NULL,
  version_no             INT          NOT NULL,
  background             TEXT         NOT NULL,
  learner_role           VARCHAR(128) NOT NULL,
  ai_role                VARCHAR(128) NOT NULL,
  communication_goal     VARCHAR(512) NOT NULL,
  opening_text           TEXT         NOT NULL,
  rules_json             JSON         NOT NULL,
  initial_state_json     JSON         NOT NULL,
  completion_rules_json  JSON         NOT NULL,
  feedback_policy_json   JSON         NULL,
  created_at             DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_scenario_version (scenario_id, version_no),
  CONSTRAINT fk_sv_scenario FOREIGN KEY (scenario_id) REFERENCES scenarios(id)
);

CREATE TABLE IF NOT EXISTS learning_instances (
  id                   BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id              BIGINT      NOT NULL,
  scenario_id          BIGINT      NOT NULL,
  scenario_version_id  BIGINT      NOT NULL,
  -- A1 to C1, chosen by the learner
  level                VARCHAR(2)  NOT NULL,
  lifecycle_status     VARCHAR(32) NOT NULL DEFAULT 'active',
  -- Set on completion. FALSE: too many model answers were read, so the next level stays locked.
  passed               BOOLEAN     NULL,
  started_at           DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  last_interacted_at   DATETIME    NULL,
  completed_at         DATETIME    NULL,
  abandoned_at         DATETIME    NULL,
  created_at           DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at           DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_li_user FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT fk_li_scenario FOREIGN KEY (scenario_id) REFERENCES scenarios(id),
  CONSTRAINT fk_li_version FOREIGN KEY (scenario_version_id) REFERENCES scenario_versions(id)
);

CREATE TABLE IF NOT EXISTS instance_states (
  instance_id         BIGINT PRIMARY KEY,
  state_version       INT          NOT NULL DEFAULT 0,
  task_progress_json  JSON         NOT NULL,
  facts_json          JSON         NOT NULL,
  completion_status   VARCHAR(32)  NOT NULL DEFAULT 'in_progress',
  updated_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_is_instance FOREIGN KEY (instance_id) REFERENCES learning_instances(id)
);

CREATE TABLE IF NOT EXISTS interaction_turns (
  id                  BIGINT PRIMARY KEY AUTO_INCREMENT,
  instance_id         BIGINT       NOT NULL,
  user_id             BIGINT       NOT NULL,
  client_turn_key     VARCHAR(128) NOT NULL,
  status              VARCHAR(32)  NOT NULL,
  input_text          TEXT         NOT NULL,
  failure_code        VARCHAR(64)  NULL,
  failure_message     VARCHAR(512) NULL,
  committed_event_id  BIGINT       NULL,
  created_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished_at         DATETIME     NULL,
  attempt_token       VARCHAR(36)  NULL,
  attempt_started_at  DATETIME     NULL,
  UNIQUE KEY uk_turn_key (instance_id, client_turn_key),
  CONSTRAINT fk_it_instance FOREIGN KEY (instance_id) REFERENCES learning_instances(id),
  CONSTRAINT fk_it_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS committed_events (
  id                    BIGINT PRIMARY KEY AUTO_INCREMENT,
  instance_id           BIGINT       NOT NULL,
  turn_id               BIGINT       NULL,
  sequence_no           INT          NOT NULL,
  event_type            VARCHAR(64)  NOT NULL,
  input_text            TEXT         NULL,
  presentation_text     TEXT         NOT NULL,
  accepted_effects_json JSON         NOT NULL,
  state_version_after   INT          NOT NULL,
  created_at            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_event_seq (instance_id, sequence_no),
  CONSTRAINT fk_ce_instance FOREIGN KEY (instance_id) REFERENCES learning_instances(id),
  CONSTRAINT fk_ce_turn FOREIGN KEY (turn_id) REFERENCES interaction_turns(id)
);

CREATE TABLE IF NOT EXISTS learning_feedbacks (
  id                       BIGINT PRIMARY KEY AUTO_INCREMENT,
  instance_id              BIGINT       NOT NULL UNIQUE,
  goal_completion_summary  TEXT         NULL,
  strengths_json           JSON         NULL,
  improvements_json        JSON         NULL,
  detail_json              JSON         NULL,
  helpful_mark             VARCHAR(32)  NULL,
  status                   VARCHAR(32)  NOT NULL DEFAULT 'pending',
  generation_token         VARCHAR(36)  NULL,
  generation_started_at    DATETIME     NULL,
  created_at               DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at               DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_lf_instance FOREIGN KEY (instance_id) REFERENCES learning_instances(id)
);

CREATE TABLE IF NOT EXISTS learning_scores (
  instance_id BIGINT       NOT NULL,
  -- grammar, words, tone or tasks
  skill       VARCHAR(8)   NOT NULL,
  -- 1 to 5
  stars       TINYINT      NOT NULL,
  reason      VARCHAR(200) NOT NULL,
  PRIMARY KEY (instance_id, skill),
  CONSTRAINT fk_ls_instance FOREIGN KEY (instance_id) REFERENCES learning_instances(id)
);

CREATE TABLE IF NOT EXISTS ai_call_logs (
  id                BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id           BIGINT       NOT NULL,
  -- turn, feedback, hint, correction, draft, own or review
  kind              VARCHAR(16)  NOT NULL,
  -- Both empty for calls outside of a practice
  instance_id       BIGINT       NULL,
  turn_id           BIGINT       NULL,
  provider          VARCHAR(64)  NOT NULL,
  status            VARCHAR(32)  NOT NULL,
  latency_ms        INT          NULL,
  -- As reported by the model service, empty in demo mode
  prompt_tokens     INT          NULL,
  completion_tokens INT          NULL,
  error_summary     VARCHAR(512) NULL,
  created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_acl_user_day (user_id, created_at),
  CONSTRAINT fk_acl_user FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT fk_acl_turn FOREIGN KEY (turn_id) REFERENCES interaction_turns(id),
  CONSTRAINT fk_acl_instance FOREIGN KEY (instance_id) REFERENCES learning_instances(id)
);

CREATE TABLE IF NOT EXISTS sentence_corrections (
  id                BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id           BIGINT        NOT NULL,
  client_request_id CHAR(36)      NOT NULL,
  original_text     VARCHAR(500)  NOT NULL,
  corrected_text    VARCHAR(1000) NOT NULL,
  explanation       VARCHAR(1000) NOT NULL,
  -- See ErrorType; NULL when nothing was changed or the kind is unknown
  error_type        VARCHAR(16)   NULL,
  source            VARCHAR(8)    NOT NULL,
  created_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_correction_request (user_id, client_request_id),
  KEY idx_correction_history (user_id, id),
  KEY idx_correction_type (user_id, error_type, id),
  CONSTRAINT fk_correction_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS daily_checkins (
  user_id BIGINT NOT NULL,
  check_date DATE NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id, check_date),
  CONSTRAINT fk_checkin_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- The learning map: chapters follow each other, each with one island for every season and six plots on it.
CREATE TABLE IF NOT EXISTS study_chapters (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(20) NOT NULL,
  position INT NOT NULL,
  -- Number of the last save, the same in every row
  revision INT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS study_islands (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  chapter_id BIGINT NOT NULL,
  -- spring, summer, autumn or winter
  season VARCHAR(6) NOT NULL,
  title VARCHAR(20) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_island_season (chapter_id, season),
  CONSTRAINT fk_island_chapter FOREIGN KEY (chapter_id) REFERENCES study_chapters(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS study_places (
  -- A scenario has one place on the whole map
  scenario_id BIGINT PRIMARY KEY,
  island_id BIGINT NOT NULL,
  -- 1 to 6 along the road; gaps are allowed
  plot INT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_island_plot (island_id, plot),
  CONSTRAINT fk_place_island FOREIGN KEY (island_id) REFERENCES study_islands(id),
  CONSTRAINT fk_place_scenario FOREIGN KEY (scenario_id) REFERENCES scenarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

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

-- Preparation material shown before a conversation. The revision detects simultaneous edits.
CREATE TABLE IF NOT EXISTS scenario_preps (
  scenario_id BIGINT PRIMARY KEY,
  revision    INT      NOT NULL DEFAULT 1,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_prep_scenario FOREIGN KEY (scenario_id) REFERENCES scenarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- word: content = word, meaning, note = example
-- sentence: content = English sentence, meaning, note = usage
-- culture: content = title, note = text
CREATE TABLE IF NOT EXISTS scenario_prep_items (
  scenario_id BIGINT       NOT NULL,
  position    INT          NOT NULL,
  kind        VARCHAR(16)  NOT NULL,
  content     VARCHAR(300) NOT NULL,
  meaning     VARCHAR(200) NULL,
  note        VARCHAR(500) NULL,
  -- basic (A1, A2), middle (B1, B2) or high (C1); NULL for every difficulty
  band        VARCHAR(8)   NULL,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (scenario_id, position),
  CONSTRAINT fk_prep_item FOREIGN KEY (scenario_id) REFERENCES scenario_preps(scenario_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- One hint per conversation state. example_shown: the learner also read the full model answer.
CREATE TABLE IF NOT EXISTS interaction_hints (
  id            BIGINT PRIMARY KEY AUTO_INCREMENT,
  instance_id   BIGINT       NOT NULL,
  state_version INT          NOT NULL,
  task_label    VARCHAR(64)  NOT NULL,
  hint_text     VARCHAR(300) NOT NULL,
  example_text  VARCHAR(300) NULL,
  example_shown BOOLEAN      NOT NULL DEFAULT FALSE,
  source        VARCHAR(8)   NOT NULL,
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_hint_state (instance_id, state_version),
  CONSTRAINT fk_hint_instance FOREIGN KEY (instance_id) REFERENCES learning_instances(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Level test: a question bank, the tests taken, and the answers of each test.
-- kind: cloze (a text with gaps), notice (something short to read) or dialogue (read aloud by the browser).
CREATE TABLE IF NOT EXISTS level_passages (
  id           BIGINT PRIMARY KEY AUTO_INCREMENT,
  code         VARCHAR(16)   NOT NULL UNIQUE,
  level        VARCHAR(2)    NOT NULL,
  kind         VARCHAR(16)   NOT NULL,
  body         VARCHAR(1000) NOT NULL,
  active       BOOLEAN       NOT NULL DEFAULT TRUE,
  created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_passage_level (level, kind)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- A question without a passage tests the use of English. Inactive questions only appear in old results.
CREATE TABLE IF NOT EXISTS level_questions (
  id           BIGINT PRIMARY KEY AUTO_INCREMENT,
  code         VARCHAR(16)  NOT NULL UNIQUE,
  level        VARCHAR(2)   NOT NULL,
  passage_id   BIGINT       NULL,
  prompt       VARCHAR(300) NOT NULL,
  option_a     VARCHAR(100) NOT NULL,
  option_b     VARCHAR(100) NOT NULL,
  option_c     VARCHAR(100) NOT NULL,
  option_d     VARCHAR(100) NULL,
  answer_index TINYINT      NOT NULL,
  explanation  VARCHAR(300) NOT NULL,
  active       BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_question_level (level),
  CONSTRAINT fk_level_question_passage FOREIGN KEY (passage_id) REFERENCES level_passages(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- stage: the one being answered, 1 to 3; 0 marks tests from before there were stages.
-- listening is FALSE when the learner could not hear the dialogues.
CREATE TABLE IF NOT EXISTS level_tests (
  id           BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id      BIGINT     NOT NULL,
  stage        TINYINT    NOT NULL DEFAULT 0,
  listening    BOOLEAN    NOT NULL DEFAULT TRUE,
  result_level VARCHAR(2) NULL,
  created_at   DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished_at  DATETIME   NULL,
  KEY idx_level_test_user (user_id, id),
  CONSTRAINT fk_level_test_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- chosen_index stays NULL when the question was left blank.
CREATE TABLE IF NOT EXISTS level_test_answers (
  test_id      BIGINT  NOT NULL,
  position     INT     NOT NULL,
  stage        TINYINT NOT NULL DEFAULT 0,
  question_id  BIGINT  NOT NULL,
  chosen_index TINYINT NULL,

  PRIMARY KEY (test_id, position),
  UNIQUE KEY uk_level_test_question (test_id, question_id),
  CONSTRAINT fk_level_answer_test FOREIGN KEY (test_id) REFERENCES level_tests(id),
  CONSTRAINT fk_level_answer_question FOREIGN KEY (question_id) REFERENCES level_questions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- What administrators did, written together with the change itself. Entries are never changed or removed.
CREATE TABLE IF NOT EXISTS admin_logs (
  id         BIGINT PRIMARY KEY AUTO_INCREMENT,
  admin_id   BIGINT       NOT NULL,
  action     VARCHAR(32)  NOT NULL,
  target     VARCHAR(200) NOT NULL,
  detail     VARCHAR(500) NULL,
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_admin_log_user FOREIGN KEY (admin_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Only settings that were changed have a row, see SystemSettings for the rest.
CREATE TABLE IF NOT EXISTS system_settings (
  name          VARCHAR(32)  PRIMARY KEY,
  setting_value VARCHAR(100) NOT NULL,
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- body holds the blocks of the text as JSON. A notice without an end stays until it is deleted.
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
