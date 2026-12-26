-- Study paths become one big map: chapters, four islands in each, six plots on every island.
-- Run in the current application database. Safe to run again: the map is only filled while there is no chapter.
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

-- Empty stand-ins, so that the script also runs where the paths are gone already.
CREATE TABLE IF NOT EXISTS study_paths (id VARCHAR(36) PRIMARY KEY, published BOOLEAN, position INT) DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS study_steps (path_id VARCHAR(36), step_no INT, scenario_id BIGINT) DEFAULT CHARSET=utf8mb4;

START TRANSACTION;
INSERT INTO study_chapters(title, position) SELECT '启程', 1 WHERE NOT EXISTS (SELECT 1 FROM study_chapters);
SET @chapter = IF(ROW_COUNT() = 1, LAST_INSERT_ID(), 0);
INSERT INTO study_islands(chapter_id, season, title) SELECT @chapter, 'spring', '湖畔绿野' WHERE @chapter > 0;
INSERT INTO study_islands(chapter_id, season, title) SELECT @chapter, 'summer', '椰风海湾' WHERE @chapter > 0;
INSERT INTO study_islands(chapter_id, season, title) SELECT @chapter, 'autumn', '红叶山谷' WHERE @chapter > 0;
INSERT INTO study_islands(chapter_id, season, title) SELECT @chapter, 'winter', '雪原小镇' WHERE @chapter > 0;

-- The scenarios that came with the project go to the island that suits them.
INSERT INTO study_places(scenario_id, island_id, plot)
SELECT DISTINCT s.id, i.id, w.plot
FROM (VALUES
  ROW('coffee-shop-order', 'spring', 1),
  ROW('asking-directions', 'spring', 3),
  ROW('restaurant-ordering', 'spring', 5),
  ROW('airport-check-in', 'summer', 1),
  ROW('hotel-check-in', 'summer', 3),
  ROW('clothes-shopping', 'summer', 5),
  ROW('doctor-visit', 'autumn', 2),
  ROW('job-interview', 'autumn', 4),
  ROW('public-debate', 'winter', 1),
  ROW('contract-negotiation', 'winter', 3)
) AS w(code, season, plot) JOIN scenarios s ON s.code = w.code COLLATE utf8mb4_unicode_ci
JOIN study_steps t ON t.scenario_id = s.id JOIN study_paths p ON p.id = t.path_id AND p.published = TRUE
JOIN study_islands i ON i.chapter_id = @chapter AND i.season = w.season COLLATE utf8mb4_unicode_ci;

-- All others follow the last house of an island, starting with winter. What finds no plot waits beside the map.
INSERT INTO study_places(scenario_id, island_id, plot)
WITH free AS (
  SELECT i.id AS island_id, n.plot, ROW_NUMBER() OVER (ORDER BY i.id DESC, n.plot) AS place
  FROM study_islands i JOIN (VALUES ROW(1), ROW(2), ROW(3), ROW(4), ROW(5), ROW(6)) AS n(plot)
  WHERE i.chapter_id = @chapter
    AND NOT EXISTS (SELECT 1 FROM study_places h WHERE h.island_id = i.id AND h.plot >= n.plot)
), rest AS (
  SELECT t.scenario_id, ROW_NUMBER() OVER (ORDER BY MIN(p.position), MIN(t.step_no), t.scenario_id) AS place
  FROM study_steps t JOIN study_paths p ON p.id = t.path_id AND p.published = TRUE
  WHERE NOT EXISTS (SELECT 1 FROM study_places h WHERE h.scenario_id = t.scenario_id)
  GROUP BY t.scenario_id
)
SELECT rest.scenario_id, free.island_id, free.plot FROM rest JOIN free ON free.place = rest.place;
COMMIT;

DROP TABLE study_steps;
DROP TABLE study_paths;
