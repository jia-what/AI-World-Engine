-- Seed data for V1 vertical slice: Hotel Check-in
USE ai_english_learning;

INSERT INTO scenarios (code, title, summary, difficulty, topic, publish_status, created_by)
VALUES (
  'hotel-check-in',
  'Hotel Check-in',
  'Practice checking into a hotel in English.',
  'A2',
  'hotel',
  'published',
  NULL
)
ON DUPLICATE KEY UPDATE id = scenarios.id;

INSERT INTO scenario_versions (
  scenario_id, version_no, background, learner_role, ai_role,
  communication_goal, opening_text, rules_json, initial_state_json,
  completion_rules_json, feedback_policy_json
) SELECT s.id,
  1,
  'You arrive at the Grand Hotel front desk after a long flight.',
  'Traveler',
  'Front desk clerk',
  'Successfully check in and receive your room key.',
  'Welcome to the Grand Hotel. How may I help you today?',
  JSON_OBJECT(
    'language', 'en',
    'mustStayInRole', true,
    'forbiddenTopics', JSON_ARRAY('politics', 'violence'),
    'taskLabels', JSON_ARRAY(
      JSON_OBJECT('key', 'greeted', 'label', '向前台说明来意'),
      JSON_OBJECT('key', 'providedName', 'label', '告知预订姓名'),
      JSON_OBJECT('key', 'providedId', 'label', '出示证件'),
      JSON_OBJECT('key', 'receivedKey', 'label', '领取房卡')
    )
  ),
  JSON_OBJECT(
    'taskProgress', JSON_OBJECT(
      'greeted', false,
      'providedName', false,
      'providedId', false,
      'receivedKey', false
    ),
    'facts', JSON_OBJECT(
      'location', 'front_desk',
      'reservationName', CAST('null' AS JSON)
    ),
    'completionStatus', 'in_progress'
  ),
  JSON_OBJECT(
    'requiredFlags', JSON_ARRAY('providedName', 'providedId', 'receivedKey'),
    'maxExtraTurns', 2
  ),
  JSON_OBJECT(
    'focus', JSON_ARRAY('politeness', 'clarity', 'task_completion')
  )
FROM scenarios s WHERE s.code = 'hotel-check-in'
ON DUPLICATE KEY UPDATE id = scenario_versions.id;

UPDATE scenarios s JOIN scenario_versions sv ON sv.scenario_id = s.id AND sv.version_no = 1
SET s.current_version_id = sv.id
WHERE s.code = 'hotel-check-in' AND s.current_version_id IS NULL;

-- Second scenario: Restaurant Ordering (proves scenario-independent Runtime)
INSERT INTO scenarios (code, title, summary, difficulty, topic, publish_status, created_by)
VALUES (
  'restaurant-ordering',
  'Restaurant Ordering',
  'Practice ordering food and paying the bill in a restaurant.',
  'A2',
  'restaurant',
  'published',
  NULL
)
ON DUPLICATE KEY UPDATE id = scenarios.id;

INSERT INTO scenario_versions (
  scenario_id, version_no, background, learner_role, ai_role,
  communication_goal, opening_text, rules_json, initial_state_json,
  completion_rules_json, feedback_policy_json
) SELECT s.id,
  1,
  'You walk into Bella Pasta for a casual lunch.',
  'Customer',
  'Waiter',
  'Order a meal and successfully pay the bill.',
  'Good afternoon! Table for one? Here is our menu.',
  JSON_OBJECT(
    'language', 'en',
    'mustStayInRole', true,
    'forbiddenTopics', JSON_ARRAY('politics', 'violence'),
    'taskLabels', JSON_ARRAY(
      JSON_OBJECT('key', 'greeted', 'label', '和服务员打招呼'),
      JSON_OBJECT('key', 'ordered', 'label', '点餐'),
      JSON_OBJECT('key', 'paid', 'label', '结账付款')
    )
  ),
  JSON_OBJECT(
    'taskProgress', JSON_OBJECT(
      'greeted', false,
      'ordered', false,
      'paid', false
    ),
    'facts', JSON_OBJECT(
      'location', 'restaurant',
      'orderedItem', CAST('null' AS JSON)
    ),
    'completionStatus', 'in_progress'
  ),
  JSON_OBJECT(
    'requiredFlags', JSON_ARRAY('ordered', 'paid'),
    'maxExtraTurns', 2
  ),
  JSON_OBJECT(
    'focus', JSON_ARRAY('politeness', 'clarity', 'task_completion')
  )
FROM scenarios s WHERE s.code = 'restaurant-ordering'
ON DUPLICATE KEY UPDATE id = scenario_versions.id;

UPDATE scenarios s JOIN scenario_versions sv ON sv.scenario_id = s.id AND sv.version_no = 1
SET s.current_version_id = sv.id
WHERE s.code = 'restaurant-ordering' AND s.current_version_id IS NULL;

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
