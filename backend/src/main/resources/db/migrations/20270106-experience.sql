-- The introduction for new learners, scenarios that learners write for themselves, and a room of its own for a scenario.
-- Run in the current application database. Safe to run again.
SET NAMES utf8mb4;

SET @new_tour = (SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'users' AND column_name = 'toured') = 0;
SET @change = IF(@new_tour,
  'ALTER TABLE users ADD COLUMN toured BOOLEAN NOT NULL DEFAULT FALSE AFTER daily_reviews, ADD COLUMN start_level VARCHAR(2) NULL AFTER toured', 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;
-- Whoever has practised before knows the way.
SET @change = IF(@new_tour, 'UPDATE users SET toured = TRUE WHERE id IN (SELECT user_id FROM learning_instances)', 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;

SET @new_room = (SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'scenarios' AND column_name = 'room') = 0;
SET @change = IF(@new_room,
  'ALTER TABLE scenarios ADD COLUMN room VARCHAR(16) NULL AFTER place, ADD COLUMN owner_id BIGINT NULL AFTER created_by, ADD COLUMN idea VARCHAR(200) NULL AFTER owner_id, ADD CONSTRAINT fk_scenario_owner FOREIGN KEY (owner_id) REFERENCES users(id)', 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;
-- The pictures behind the conversation of scenarios that shared one so far
SET @change = IF(@new_room, "UPDATE scenarios SET room = CASE code
    WHEN 'train-ticket' THEN 'tickets' WHEN 'haircut' THEN 'barber' WHEN 'cinema-tickets' THEN 'cinema'
    WHEN 'stargazing' THEN 'stars' WHEN 'campsite' THEN 'camp' WHEN 'bank-account' THEN 'counter'
    WHEN 'post-office' THEN 'counter' WHEN 'night-market' THEN 'bazaar' WHEN 'farmers-market' THEN 'bazaar'
    WHEN 'surf-lesson' THEN 'beach' WHEN 'bike-rental' THEN 'beach' WHEN 'whale-watching' THEN 'beach'
  END", 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;
