-- Stop the backend first. Select the intended database before running ONCE.
-- New installations already have these columns in schema.sql.
ALTER TABLE interaction_turns
  ADD COLUMN attempt_token VARCHAR(36) NULL;
ALTER TABLE interaction_turns
  ADD COLUMN attempt_started_at DATETIME NULL;

ALTER TABLE learning_feedbacks
  ADD COLUMN generation_token VARCHAR(36) NULL;
ALTER TABLE learning_feedbacks
  ADD COLUMN generation_started_at DATETIME NULL;
