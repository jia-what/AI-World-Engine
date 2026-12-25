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
    ),
    'taskExamples', JSON_OBJECT(
      'greeted', 'Hello, I''d like to check in, please.',
      'providedName', 'I have a reservation under the name Li Ming.',
      'providedId', 'Here is my passport.',
      'receivedKey', 'Could I have my room key, please?'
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
    ),
    'taskExamples', JSON_OBJECT(
      'greeted', 'Hello. A table for one, please.',
      'ordered', 'I''d like the tomato pasta, please.',
      'paid', 'Could I have the bill, please?'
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

-- Preparation material. Seeded only once, so administrator edits are kept.
START TRANSACTION;
INSERT INTO scenario_preps(scenario_id)
SELECT s.id FROM scenarios s WHERE s.code = 'hotel-check-in'
AND NOT EXISTS (SELECT 1 FROM scenario_preps p WHERE p.scenario_id = s.id);
SET @created_prep = ROW_COUNT();
INSERT INTO scenario_prep_items(scenario_id, position, kind, content, meaning, note)
SELECT s.id, item.* FROM scenarios s JOIN (VALUES
  ROW(1, 'word', 'reservation', '预订', 'I have a reservation for two nights.'),
  ROW(2, 'word', 'front desk', '前台', 'Please leave your key at the front desk.'),
  ROW(3, 'word', 'check in', '办理入住', 'I would like to check in, please.'),
  ROW(4, 'word', 'passport', '护照', 'Here is my passport.'),
  ROW(5, 'word', 'single room', '单人间', 'I booked a single room.'),
  ROW(6, 'word', 'deposit', '押金', 'Do I need to pay a deposit?'),
  ROW(7, 'word', 'room key', '房卡，房间钥匙', 'Could I have my room key, please?'),
  ROW(8, 'word', 'breakfast', '早餐', 'Is breakfast included?'),
  ROW(9, 'sentence', 'Hello, I''d like to check in, please.', '你好，我想办理入住。', '到前台先说明来意。'),
  ROW(10, 'sentence', 'I have a reservation under the name Li Ming.', '我用李明这个名字预订了房间。', '把 Li Ming 换成你自己的名字。'),
  ROW(11, 'sentence', 'Here is my passport.', '这是我的护照。', '递出证件时使用，也可以说 Here you are.'),
  ROW(12, 'sentence', 'Could I have my room key, please?', '可以把房卡给我吗？', '用 Could I have… 提出请求比 I want… 更礼貌。'),
  ROW(13, 'sentence', 'What time is check-out?', '几点退房？', NULL),
  ROW(14, 'culture', '入住需要证件', NULL, '在国外住酒店，前台通常会查看护照，并可能要求用信用卡预授权作为押金。'),
  ROW(15, 'culture', '多用 please 和 thank you', NULL, '英语里提出请求时加上 please、得到帮助后说 thank you，是基本的礼貌。')
) AS item(position, kind, content, meaning, note)
WHERE @created_prep = 1 AND s.code = 'hotel-check-in';

INSERT INTO scenario_preps(scenario_id)
SELECT s.id FROM scenarios s WHERE s.code = 'restaurant-ordering'
AND NOT EXISTS (SELECT 1 FROM scenario_preps p WHERE p.scenario_id = s.id);
SET @created_prep = ROW_COUNT();
INSERT INTO scenario_prep_items(scenario_id, position, kind, content, meaning, note)
SELECT s.id, item.* FROM scenarios s JOIN (VALUES
  ROW(1, 'word', 'menu', '菜单', 'Could I see the menu, please?'),
  ROW(2, 'word', 'order', '点餐', 'I would like to order now.'),
  ROW(3, 'word', 'recommend', '推荐', 'What do you recommend?'),
  ROW(4, 'word', 'main course', '主菜', 'I will have pasta as my main course.'),
  ROW(5, 'word', 'dessert', '甜点', 'Would you like some dessert?'),
  ROW(6, 'word', 'allergic', '过敏的', 'I am allergic to nuts.'),
  ROW(7, 'word', 'bill', '账单', 'Could we have the bill, please?'),
  ROW(8, 'word', 'tip', '小费', 'Is the tip included?'),
  ROW(9, 'sentence', 'A table for one, please.', '一位，谢谢。', '两个人就说 A table for two, please.'),
  ROW(10, 'sentence', 'What do you recommend?', '你有什么推荐？', '拿不定主意时使用。'),
  ROW(11, 'sentence', 'I''d like the tomato pasta, please.', '我想要番茄意面。', '点餐时说 I''d like… 比 I want… 更礼貌。'),
  ROW(12, 'sentence', 'Could I have the bill, please?', '请给我账单。', '美国更常说 check。'),
  ROW(13, 'sentence', 'Can I pay by card?', '可以刷卡吗？', NULL),
  ROW(14, 'culture', '小费习惯', NULL, '在美国的餐厅，通常要付餐费 15%–20% 的小费；在英国，先看账单是否已包含服务费。'),
  ROW(15, 'culture', '叫服务员', NULL, '用眼神或轻轻抬手示意，再说 Excuse me，不要大声喊 Waiter!')
) AS item(position, kind, content, meaning, note)
WHERE @created_prep = 1 AND s.code = 'restaurant-ordering';
COMMIT;
