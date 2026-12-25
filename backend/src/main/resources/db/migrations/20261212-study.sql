-- Apply in the application database after seeding the two standard scenarios.
CREATE TABLE IF NOT EXISTS daily_checkins (
  user_id BIGINT NOT NULL,
  check_date DATE NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id, check_date),
  CONSTRAINT fk_checkin_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS study_paths (
  id VARCHAR(36) PRIMARY KEY,
  title VARCHAR(60) NOT NULL,
  difficulty VARCHAR(2) NOT NULL,
  published BOOLEAN NOT NULL DEFAULT FALSE,
  revision INT NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS study_steps (
  path_id VARCHAR(36) NOT NULL,
  step_no INT NOT NULL,
  scenario_id BIGINT NOT NULL,
  PRIMARY KEY (path_id, step_no),
  UNIQUE KEY uk_path_scenario (path_id, scenario_id),
  CONSTRAINT fk_step_path FOREIGN KEY (path_id) REFERENCES study_paths(id),
  CONSTRAINT fk_step_scenario FOREIGN KEY (scenario_id) REFERENCES scenarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Seed only once. Re-running this script must preserve administrator edits.
START TRANSACTION;
INSERT INTO study_paths(id, title, difficulty, published)
SELECT 'travel-a2', '旅行英语入门', 'A2', TRUE
WHERE (SELECT COUNT(*) FROM scenarios WHERE code IN ('hotel-check-in', 'restaurant-ordering')
       AND publish_status = 'published' AND current_version_id IS NOT NULL) = 2
AND NOT EXISTS (SELECT 1 FROM study_paths WHERE id = 'travel-a2');
SET @created_path = ROW_COUNT();
INSERT INTO study_steps(path_id, step_no, scenario_id)
SELECT 'travel-a2', CASE WHEN code = 'hotel-check-in' THEN 1 ELSE 2 END, id
FROM scenarios WHERE @created_path = 1 AND code IN ('hotel-check-in', 'restaurant-ordering');
COMMIT;
