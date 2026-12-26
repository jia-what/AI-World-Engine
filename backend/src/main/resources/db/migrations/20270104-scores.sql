-- Every finished conversation gets four scores, corrected sentences know their kind of mistake, and a scenario can say
-- what it trains most. Run in the current application database. Safe to run again.
CREATE TABLE IF NOT EXISTS learning_scores (
  instance_id BIGINT       NOT NULL,
  -- grammar, words, tone or tasks
  skill       VARCHAR(8)   NOT NULL,
  -- 1 to 5
  stars       TINYINT      NOT NULL,
  reason      VARCHAR(200) NOT NULL,
  PRIMARY KEY (instance_id, skill),
  CONSTRAINT fk_ls_instance FOREIGN KEY (instance_id) REFERENCES learning_instances(id)
);

SET @change = IF((SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'sentence_corrections' AND column_name = 'error_type') = 0,
  'ALTER TABLE sentence_corrections
     ADD COLUMN error_type VARCHAR(16) NULL AFTER explanation,
     ADD KEY idx_correction_type (user_id, error_type, id)', 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;

SET @new_column = (SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'scenarios' AND column_name = 'focus') = 0;
SET @change = IF(@new_column, 'ALTER TABLE scenarios ADD COLUMN focus VARCHAR(8) NULL AFTER place', 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;

-- Only the first time: an administrator may have changed or cleared it since.
UPDATE scenarios SET focus = CASE
    WHEN code IN ('doctor-visit', 'vet-visit', 'police-report', 'car-breakdown', 'asking-directions', 'post-office',
                  'lighthouse-keeper', 'baking-class', 'startup-pitch') THEN 'grammar'
    WHEN code IN ('restaurant-ordering', 'coffee-shop-order', 'clothes-shopping', 'surf-lesson', 'ski-rental',
                  'farmers-market', 'bike-rental', 'train-ticket', 'haircut', 'cinema-tickets', 'night-market',
                  'pharmacy', 'stargazing', 'bank-account') THEN 'words'
    WHEN code IN ('hotel-check-in', 'airport-check-in', 'job-interview', 'public-debate', 'contract-negotiation',
                  'new-neighbour', 'whale-watching', 'flat-viewing', 'campsite', 'party-small-talk',
                  'refund-call') THEN 'tone'
  END
WHERE @new_column;
