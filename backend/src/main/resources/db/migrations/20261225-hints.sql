-- Conversation hints. Run in the current application database. Safe to run again.
-- One hint per conversation state. The number of hints is shown to the learner and used in statistics.
CREATE TABLE IF NOT EXISTS interaction_hints (
  id            BIGINT PRIMARY KEY AUTO_INCREMENT,
  instance_id   BIGINT       NOT NULL,
  state_version INT          NOT NULL,
  task_label    VARCHAR(64)  NOT NULL,
  hint_text     VARCHAR(300) NOT NULL,
  example_text  VARCHAR(300) NULL,
  source        VARCHAR(8)   NOT NULL,
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_hint_state (instance_id, state_version),
  CONSTRAINT fk_hint_instance FOREIGN KEY (instance_id) REFERENCES learning_instances(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Example sentences used when no model is available.
UPDATE scenario_versions sv JOIN scenarios s ON s.id = sv.scenario_id
SET sv.rules_json = JSON_SET(sv.rules_json, '$.taskExamples', JSON_OBJECT(
  'greeted', 'Hello, I''d like to check in, please.', 'providedName', 'I have a reservation under the name Li Ming.',
  'providedId', 'Here is my passport.', 'receivedKey', 'Could I have my room key, please?'))
WHERE s.code = 'hotel-check-in' AND sv.version_no = 1
  AND NOT JSON_CONTAINS_PATH(sv.rules_json, 'one', '$.taskExamples');

UPDATE scenario_versions sv JOIN scenarios s ON s.id = sv.scenario_id
SET sv.rules_json = JSON_SET(sv.rules_json, '$.taskExamples', JSON_OBJECT(
  'greeted', 'Hello. A table for one, please.', 'ordered', 'I''d like the tomato pasta, please.',
  'paid', 'Could I have the bill, please?'))
WHERE s.code = 'restaurant-ordering' AND sv.version_no = 1
  AND NOT JSON_CONTAINS_PATH(sv.rules_json, 'one', '$.taskExamples');
