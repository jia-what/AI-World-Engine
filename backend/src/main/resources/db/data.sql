-- Seed data for V1 vertical slice: Hotel Check-in
USE ai_english_learning;

INSERT INTO scenarios (id, code, title, summary, difficulty, topic, publish_status, created_by)
VALUES (
  1,
  'hotel-check-in',
  'Hotel Check-in',
  'Practice checking into a hotel in English.',
  'A2',
  'hotel',
  'published',
  NULL
)
ON DUPLICATE KEY UPDATE title = VALUES(title);

INSERT INTO scenario_versions (
  id, scenario_id, version_no, background, learner_role, ai_role,
  communication_goal, opening_text, rules_json, initial_state_json,
  completion_rules_json, feedback_policy_json
) VALUES (
  1,
  1,
  1,
  'You arrive at the Grand Hotel front desk after a long flight.',
  'Traveler',
  'Front desk clerk',
  'Successfully check in and receive your room key.',
  'Welcome to the Grand Hotel. How may I help you today?',
  JSON_OBJECT(
    'language', 'en',
    'mustStayInRole', true,
    'forbiddenTopics', JSON_ARRAY('politics', 'violence')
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
)
ON DUPLICATE KEY UPDATE
  opening_text = VALUES(opening_text),
  completion_rules_json = VALUES(completion_rules_json);

UPDATE scenarios SET current_version_id = 1 WHERE id = 1;

-- Second scenario: Restaurant Ordering (proves scenario-independent Runtime)
INSERT INTO scenarios (id, code, title, summary, difficulty, topic, publish_status, created_by)
VALUES (
  2,
  'restaurant-ordering',
  'Restaurant Ordering',
  'Practice ordering food and paying the bill in a restaurant.',
  'A2',
  'restaurant',
  'published',
  NULL
)
ON DUPLICATE KEY UPDATE title = VALUES(title);

INSERT INTO scenario_versions (
  id, scenario_id, version_no, background, learner_role, ai_role,
  communication_goal, opening_text, rules_json, initial_state_json,
  completion_rules_json, feedback_policy_json
) VALUES (
  2,
  2,
  1,
  'You walk into Bella Pasta for a casual lunch.',
  'Customer',
  'Waiter',
  'Order a meal and successfully pay the bill.',
  'Good afternoon! Table for one? Here is our menu.',
  JSON_OBJECT(
    'language', 'en',
    'mustStayInRole', true,
    'forbiddenTopics', JSON_ARRAY('politics', 'violence')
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
)
ON DUPLICATE KEY UPDATE
  opening_text = VALUES(opening_text),
  completion_rules_json = VALUES(completion_rules_json);

UPDATE scenarios SET current_version_id = 2 WHERE id = 2;
