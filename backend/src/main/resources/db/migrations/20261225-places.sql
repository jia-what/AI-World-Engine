-- Buildings on the learner's map, and Chinese names for the seeded scenarios.
-- Run in the current application database. Safe to run again: the rows are only changed when the column is new,
-- and a scenario that was renamed keeps its name.
SET @is_new = (SELECT COUNT(*) = 0 FROM information_schema.columns
               WHERE table_schema = DATABASE() AND table_name = 'scenarios' AND column_name = 'place');
SET @change = IF(@is_new, 'ALTER TABLE scenarios ADD COLUMN place VARCHAR(16) NOT NULL DEFAULT ''house'' AFTER topic', 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;

-- Scenarios without a building of their own take turns through the six common houses.
UPDATE scenarios s JOIN (
  SELECT id, ROW_NUMBER() OVER (ORDER BY id) AS n FROM scenarios
  WHERE code NOT IN ('hotel-check-in', 'restaurant-ordering', 'coffee-shop-order', 'asking-directions',
    'airport-check-in', 'clothes-shopping', 'doctor-visit', 'job-interview')
) c ON c.id = s.id
SET s.place = ELT(1 + MOD(c.n - 1, 6), 'house', 'thatch', 'cabin', 'mill', 'row', 'market')
WHERE @is_new;

UPDATE scenarios s JOIN (VALUES
  ROW('hotel-check-in', 'Hotel Check-in', '酒店入住', 'hotel'),
  ROW('restaurant-ordering', 'Restaurant Ordering', '餐厅点餐', 'restaurant'),
  ROW('coffee-shop-order', 'Coffee Shop Order', '咖啡店点单', 'coffee'),
  ROW('asking-directions', 'Asking for Directions', '问路', 'directions'),
  ROW('airport-check-in', 'Airport Check-in', '机场值机', 'airport'),
  ROW('clothes-shopping', 'Clothes Shopping', '买衣服', 'clothes'),
  ROW('doctor-visit', 'Doctor Visit', '看医生', 'doctor'),
  ROW('job-interview', 'Job Interview', '求职面试', 'interview')
) AS v(code, old_title, title, place) ON v.code COLLATE utf8mb4_unicode_ci = s.code
SET s.place = IF(@is_new, v.place, s.place),
    s.title = IF(s.title = v.old_title COLLATE utf8mb4_unicode_ci, v.title, s.title);
