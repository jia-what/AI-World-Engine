-- A stamp as picture, daily goals, and a version that signs out other devices after a new password.
-- Run in the current application database. Safe to run again.
SET @change = IF((SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'users' AND column_name = 'stamp') = 0,
  'ALTER TABLE users ADD COLUMN stamp VARCHAR(16) NOT NULL DEFAULT ''meadow'' AFTER status, ADD COLUMN daily_turns INT NOT NULL DEFAULT 10 AFTER stamp, ADD COLUMN daily_reviews INT NOT NULL DEFAULT 15 AFTER daily_turns, ADD COLUMN token_version INT NOT NULL DEFAULT 0 AFTER daily_reviews', 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;
