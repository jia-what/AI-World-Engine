-- A practice only counts as passed when the model answers of at most half of its tasks were read.
-- Run in the current application database. Safe to run again.
SET @change = IF((SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'interaction_hints' AND column_name = 'example_shown') = 0,
  'ALTER TABLE interaction_hints ADD COLUMN example_shown BOOLEAN NOT NULL DEFAULT FALSE AFTER example_text', 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;

SET @change = IF((SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'learning_instances' AND column_name = 'passed') = 0,
  'ALTER TABLE learning_instances ADD COLUMN passed BOOLEAN NULL AFTER lifecycle_status', 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;

-- What was completed before this rule stays passed.
UPDATE learning_instances SET passed = TRUE, updated_at = updated_at WHERE lifecycle_status = 'completed' AND passed IS NULL;
