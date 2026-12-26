-- One path is one map: step_no becomes the number of a plot (1 to 6, gaps allowed), position the order of the maps.
-- Run in the current application database. Safe to run again: only paths without a position are changed.
SET @change = IF((SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'study_paths' AND column_name = 'position') = 0,
  'ALTER TABLE study_paths ADD COLUMN position INT NULL', 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;

START TRANSACTION;
-- A path with more than six steps goes on in further maps.
INSERT INTO study_paths(id, title, difficulty, published)
SELECT CONCAT(LEFT(p.id, 33), '-', part.n), CONCAT(LEFT(p.title, 56), ' ', part.n), p.difficulty, p.published
FROM study_paths p JOIN (SELECT DISTINCT path_id, CEIL(step_no / 6) AS n FROM study_steps WHERE step_no > 6) part
  ON part.path_id = p.id;
UPDATE study_steps SET path_id = CONCAT(LEFT(path_id, 33), '-', CEIL(step_no / 6)), step_no = MOD(step_no - 1, 6) + 1
WHERE step_no > 6;

-- Two or three houses stand apart instead of crowding at the start of the road.
CREATE TEMPORARY TABLE short_paths AS
SELECT p.id FROM study_paths p JOIN study_steps t ON t.path_id = p.id
WHERE p.position IS NULL GROUP BY p.id HAVING MAX(t.step_no) <= 3;
UPDATE study_steps SET step_no = step_no * 2 - 1 WHERE path_id IN (SELECT id FROM short_paths) ORDER BY step_no DESC;
DROP TEMPORARY TABLE short_paths;

UPDATE study_paths p JOIN (SELECT id, ROW_NUMBER() OVER (ORDER BY difficulty, id) AS n FROM study_paths) r ON r.id = p.id
SET p.position = r.n WHERE p.position IS NULL;
COMMIT;

ALTER TABLE study_paths MODIFY COLUMN position INT NOT NULL;
