-- The difficulty a learner chose for a practice. Earlier practices take the difficulty of their scenario.
-- Run in the current application database. Safe to run again.
SET @change = IF((SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'learning_instances' AND column_name = 'level') = 0,
  'ALTER TABLE learning_instances ADD COLUMN level VARCHAR(2) NULL AFTER scenario_version_id', 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;

UPDATE learning_instances i JOIN scenarios s ON s.id = i.scenario_id
SET i.level = IF(s.difficulty = 'C2', 'C1', s.difficulty), i.updated_at = i.updated_at
WHERE i.level IS NULL;

ALTER TABLE learning_instances MODIFY COLUMN level VARCHAR(2) NOT NULL;
