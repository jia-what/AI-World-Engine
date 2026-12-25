-- Seed data for V1 vertical slice: Hotel Check-in
USE ai_english_learning;

INSERT INTO scenarios (code, title, summary, difficulty, topic, place, publish_status, created_by)
VALUES (
  'hotel-check-in',
  '酒店入住',
  'Practice checking into a hotel in English.',
  'A2',
  'hotel',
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
INSERT INTO scenarios (code, title, summary, difficulty, topic, place, publish_status, created_by)
VALUES (
  'restaurant-ordering',
  '餐厅点餐',
  'Practice ordering food and paying the bill in a restaurant.',
  'A2',
  'restaurant',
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

-- Six more scenarios with preparation material and three study paths. Existing rows are never changed.
INSERT INTO scenarios(code, title, summary, difficulty, topic, place, publish_status)
VALUES
  ('coffee-shop-order', '咖啡店点单', 'Practice ordering a drink in a coffee shop.', 'A1', 'cafe', 'coffee', 'published'),
  ('asking-directions', '问路', 'Practice asking a stranger for the way.', 'A1', 'travel', 'directions', 'published'),
  ('airport-check-in', '机场值机', 'Practice checking in for a flight.', 'A2', 'airport', 'airport', 'published'),
  ('clothes-shopping', '买衣服', 'Practice buying clothes and asking about size and price.', 'A2', 'shopping', 'clothes', 'published'),
  ('doctor-visit', '看医生', 'Practice describing symptoms and understanding advice.', 'B1', 'health', 'doctor', 'published'),
  ('job-interview', '求职面试', 'Practice introducing yourself and answering interview questions.', 'B2', 'work', 'interview', 'published')
ON DUPLICATE KEY UPDATE id = scenarios.id;

INSERT INTO scenario_versions(scenario_id, version_no, background, learner_role, ai_role, communication_goal,
  opening_text, rules_json, initial_state_json, completion_rules_json, feedback_policy_json)
SELECT s.id, 1, v.background, v.learner_role, v.ai_role, v.goal, v.opening, CAST(v.rules AS JSON),
  CAST(v.initial_state AS JSON), CAST(v.completion AS JSON),
  JSON_OBJECT('focus', JSON_ARRAY('politeness', 'clarity', 'task_completion'))
FROM scenarios s JOIN (VALUES
  ROW('coffee-shop-order', 'You stop at a small coffee shop on your way to class.', 'Customer', 'Barista', 'Order a drink and tell the barista how you want it.', 'Hi there! What can I get for you today?',
    '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"orderedDrink","label":"点一杯饮品"},{"key":"choseSize","label":"说明杯型"},{"key":"choseHereOrToGo","label":"说明堂食还是带走"}],"taskExamples":{"orderedDrink":"I''d like a latte, please.","choseSize":"A medium one, please.","choseHereOrToGo":"To go, please."},"taskDescriptions":{"orderedDrink":"The learner orders a drink.","choseSize":"The learner chooses a size.","choseHereOrToGo":"The learner says whether the drink is for here or to go."},"demoKeywords":{"orderedDrink":["coffee","latte","cappuccino","americano","green tea","black tea","juice","hot chocolate"],"choseSize":["small","medium","large"],"choseHereOrToGo":["to go","for here","take away","takeaway","drink it here"]}}',
    '{"taskProgress":{"orderedDrink":false,"choseSize":false,"choseHereOrToGo":false},"facts":{},"completionStatus":"in_progress"}',
    '{"requiredFlags":["orderedDrink","choseSize","choseHereOrToGo"],"maxExtraTurns":2}'),
  ROW('asking-directions', 'You are in a new city and want to find the train station.', 'Tourist', 'Local resident', 'Find out how to get to the train station.', 'Hello. You look a bit lost. Are you okay?',
    '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"askedForHelp","label":"礼貌地请对方帮忙"},{"key":"askedRoute","label":"询问去火车站的路"},{"key":"askedDistance","label":"询问远近或时间"},{"key":"thankedHelper","label":"道谢"}],"taskExamples":{"askedForHelp":"Excuse me, could you help me, please?","askedRoute":"How do I get to the train station?","askedDistance":"Is it far from here?","thankedHelper":"Thank you for your help."},"taskDescriptions":{"askedForHelp":"The learner politely asks for help.","askedRoute":"The learner asks the way to the train station.","askedDistance":"The learner asks about distance or time.","thankedHelper":"The learner thanks the local resident."},"demoKeywords":{"askedForHelp":["excuse me","help me","i''m lost","i am lost"],"askedRoute":["how do i get","how can i get","where is","way to"],"askedDistance":["far","how long","near here","minutes"],"thankedHelper":["thank"]}}',
    '{"taskProgress":{"askedForHelp":false,"askedRoute":false,"askedDistance":false,"thankedHelper":false},"facts":{},"completionStatus":"in_progress"}',
    '{"requiredFlags":["askedForHelp","askedRoute","askedDistance","thankedHelper"],"maxExtraTurns":2}'),
  ROW('airport-check-in', 'You are at the airline counter two hours before your flight to London.', 'Passenger', 'Airline agent', 'Check in for your flight, drop off your bag and choose a seat.', 'Good morning. Where are you flying to today?',
    '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"statedDestination","label":"说明目的地"},{"key":"showedPassport","label":"出示护照"},{"key":"checkedBaggage","label":"托运行李"},{"key":"choseSeat","label":"选择座位"}],"taskExamples":{"statedDestination":"I''m flying to London.","showedPassport":"Here is my passport.","checkedBaggage":"I have one bag to check.","choseSeat":"Could I have a window seat, please?"},"taskDescriptions":{"statedDestination":"The learner states the destination.","showedPassport":"The learner presents a passport.","checkedBaggage":"The learner says what baggage to check in.","choseSeat":"The learner asks for a type of seat."},"demoKeywords":{"statedDestination":["flying to","fly to","going to","london"],"showedPassport":["passport"],"checkedBaggage":["bag","suitcase","luggage","carry-on"],"choseSeat":["window","aisle","seat"]}}',
    '{"taskProgress":{"statedDestination":false,"showedPassport":false,"checkedBaggage":false,"choseSeat":false},"facts":{},"completionStatus":"in_progress"}',
    '{"requiredFlags":["statedDestination","showedPassport","checkedBaggage","choseSeat"],"maxExtraTurns":2}'),
  ROW('clothes-shopping', 'You are in a clothes shop looking for something to wear to a friend''s party.', 'Customer', 'Shop assistant', 'Find something in your size and buy it.', 'Hello! Are you looking for anything special today?',
    '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"describedItem","label":"说明想买什么"},{"key":"askedSize","label":"询问尺码"},{"key":"askedToTryOn","label":"要求试穿"},{"key":"paidForItem","label":"决定购买并付款"}],"taskExamples":{"describedItem":"I''m looking for a blue shirt.","askedSize":"Do you have this in a medium?","askedToTryOn":"Can I try it on?","paidForItem":"I''ll take it. Can I pay by card?"},"taskDescriptions":{"describedItem":"The learner says what clothes they want.","askedSize":"The learner asks for a size.","askedToTryOn":"The learner asks to try the item on.","paidForItem":"The learner decides to buy and pays."},"demoKeywords":{"describedItem":["looking for","shirt","dress","jacket","trousers","sweater"],"askedSize":["size","small","medium","large"],"askedToTryOn":["try it on","try on","try this on","fitting room"],"paidForItem":["take it","pay","buy it"]}}',
    '{"taskProgress":{"describedItem":false,"askedSize":false,"askedToTryOn":false,"paidForItem":false},"facts":{},"completionStatus":"in_progress"}',
    '{"requiredFlags":["describedItem","askedSize","askedToTryOn","paidForItem"],"maxExtraTurns":2}'),
  ROW('doctor-visit', 'You have felt unwell for a few days, so you made an appointment at a clinic.', 'Patient', 'Doctor', 'Describe your symptoms and make sure you understand the treatment.', 'Good morning. Please have a seat. What seems to be the problem?',
    '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"describedSymptoms","label":"描述症状"},{"key":"saidHowLong","label":"说明持续了多久"},{"key":"mentionedAllergies","label":"说明有无过敏"},{"key":"confirmedTreatment","label":"确认用药方法"}],"taskExamples":{"describedSymptoms":"I have a sore throat and a high temperature.","saidHowLong":"It started three days ago.","mentionedAllergies":"I''m allergic to penicillin.","confirmedTreatment":"How often should I take this medicine?"},"taskDescriptions":{"describedSymptoms":"The learner describes at least one symptom.","saidHowLong":"The learner says how long the problem has lasted.","mentionedAllergies":"The learner says whether they have allergies.","confirmedTreatment":"The learner asks about or confirms the treatment."},"demoKeywords":{"describedSymptoms":["sore throat","headache","fever","temperature","cough","stomach","pain","hurts"],"saidHowLong":["ago","since","for two days","for three days","for a week","yesterday"],"mentionedAllergies":["allergic","allergy","allergies"],"confirmedTreatment":["how often","take this","take the medicine","how many times"]}}',
    '{"taskProgress":{"describedSymptoms":false,"saidHowLong":false,"mentionedAllergies":false,"confirmedTreatment":false},"facts":{},"completionStatus":"in_progress"}',
    '{"requiredFlags":["describedSymptoms","saidHowLong","mentionedAllergies","confirmedTreatment"],"maxExtraTurns":2}'),
  ROW('job-interview', 'You are interviewing for a junior position at an international company.', 'Job applicant', 'Hiring manager', 'Present your background and motivation convincingly, and ask a question about the job.', 'Thanks for coming in today. Could you start by telling me a little about yourself?',
    '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"introducedSelf","label":"介绍个人背景"},{"key":"gaveExample","label":"举例说明经历或能力"},{"key":"explainedMotivation","label":"说明应聘理由"},{"key":"askedQuestion","label":"向面试官提问"}],"taskExamples":{"introducedSelf":"I recently graduated with a degree in computer science.","gaveExample":"In my last project, I built a website for a local shop.","explainedMotivation":"I''m interested in this position because I enjoy solving real problems.","askedQuestion":"What does a typical day in this role look like?"},"taskDescriptions":{"introducedSelf":"The learner introduces their background.","gaveExample":"The learner gives a concrete example of experience or skill.","explainedMotivation":"The learner explains why they want the job.","askedQuestion":"The learner asks a relevant question about the job or company."},"demoKeywords":{"introducedSelf":["graduated","degree","major","studied","my name is","student"],"gaveExample":["project","experience","internship","worked","responsible for"],"explainedMotivation":["interested in","because","would like to join","attracted"],"askedQuestion":["what does","what is the team","could you tell me","typical day","next step"]}}',
    '{"taskProgress":{"introducedSelf":false,"gaveExample":false,"explainedMotivation":false,"askedQuestion":false},"facts":{},"completionStatus":"in_progress"}',
    '{"requiredFlags":["introducedSelf","gaveExample","explainedMotivation","askedQuestion"],"maxExtraTurns":2}')
) AS v(code, background, learner_role, ai_role, goal, opening, rules, initial_state, completion) ON v.code COLLATE utf8mb4_unicode_ci = s.code
ON DUPLICATE KEY UPDATE id = scenario_versions.id;

UPDATE scenarios s JOIN scenario_versions sv ON sv.scenario_id = s.id AND sv.version_no = 1
SET s.current_version_id = sv.id
WHERE s.current_version_id IS NULL AND s.code IN ('coffee-shop-order', 'asking-directions', 'airport-check-in', 'clothes-shopping', 'doctor-visit', 'job-interview');

START TRANSACTION;
CREATE TEMPORARY TABLE new_preps AS
SELECT s.id, s.code FROM scenarios s
WHERE s.code IN ('coffee-shop-order', 'asking-directions', 'airport-check-in', 'clothes-shopping', 'doctor-visit', 'job-interview')
  AND NOT EXISTS (SELECT 1 FROM scenario_preps p WHERE p.scenario_id = s.id);
INSERT INTO scenario_preps(scenario_id) SELECT id FROM new_preps;
INSERT INTO scenario_prep_items(scenario_id, position, kind, content, meaning, note)
SELECT n.id, item.position, item.kind, item.content, item.meaning, item.note
FROM new_preps n JOIN (VALUES
  ROW('coffee-shop-order', 1, 'word', 'latte', '拿铁咖啡', 'A latte, please.'),
  ROW('coffee-shop-order', 2, 'word', 'medium', '中杯，中等的', 'A medium coffee, please.'),
  ROW('coffee-shop-order', 3, 'word', 'to go', '带走', 'Can I have it to go?'),
  ROW('coffee-shop-order', 4, 'word', 'sugar', '糖', 'No sugar, thank you.'),
  ROW('coffee-shop-order', 5, 'word', 'milk', '牛奶', 'With a little milk, please.'),
  ROW('coffee-shop-order', 6, 'word', 'receipt', '收据', 'Can I have the receipt?'),
  ROW('coffee-shop-order', 7, 'sentence', 'I''d like a latte, please.', '我想要一杯拿铁。', '点单时用 I''d like…，比 I want… 礼貌。'),
  ROW('coffee-shop-order', 8, 'sentence', 'Can I have it to go?', '可以带走吗？', '堂食说 for here。'),
  ROW('coffee-shop-order', 9, 'sentence', 'How much is it?', '多少钱？', NULL),
  ROW('coffee-shop-order', 10, 'culture', '会被问到名字', NULL, '很多咖啡店会问你的名字并写在杯子上，做好后叫名字取餐。'),
  ROW('asking-directions', 1, 'word', 'train station', '火车站', 'The train station is near the park.'),
  ROW('asking-directions', 2, 'word', 'turn left', '左转', 'Turn left at the bank.'),
  ROW('asking-directions', 3, 'word', 'go straight', '直走', 'Go straight for two minutes.'),
  ROW('asking-directions', 4, 'word', 'corner', '拐角', 'The shop is on the corner.'),
  ROW('asking-directions', 5, 'word', 'map', '地图', 'Can you show me on the map?'),
  ROW('asking-directions', 6, 'word', 'far', '远的', 'It is not far from here.'),
  ROW('asking-directions', 7, 'sentence', 'Excuse me, could you help me, please?', '打扰一下，可以帮个忙吗？', '和陌生人说话先说 Excuse me。'),
  ROW('asking-directions', 8, 'sentence', 'How do I get to the train station?', '去火车站怎么走？', '把 the train station 换成你要去的地方。'),
  ROW('asking-directions', 9, 'sentence', 'Is it far from here?', '离这里远吗？', NULL),
  ROW('asking-directions', 10, 'culture', '先说 Excuse me', NULL, '向陌生人问路时，先说 Excuse me 引起注意，再提问，最后道谢。'),
  ROW('airport-check-in', 1, 'word', 'boarding pass', '登机牌', 'Here is your boarding pass.'),
  ROW('airport-check-in', 2, 'word', 'luggage', '行李', 'How much luggage can I take?'),
  ROW('airport-check-in', 3, 'word', 'window seat', '靠窗座位', 'I would like a window seat.'),
  ROW('airport-check-in', 4, 'word', 'aisle seat', '靠过道座位', 'An aisle seat is fine.'),
  ROW('airport-check-in', 5, 'word', 'gate', '登机口', 'Your flight leaves from gate twelve.'),
  ROW('airport-check-in', 6, 'word', 'delayed', '延误的', 'Is the flight delayed?'),
  ROW('airport-check-in', 7, 'word', 'carry-on', '随身行李', 'This is my carry-on.'),
  ROW('airport-check-in', 8, 'sentence', 'I have one bag to check.', '我有一件行李要托运。', 'check 在这里是“托运”。'),
  ROW('airport-check-in', 9, 'sentence', 'Could I have a window seat, please?', '可以给我靠窗的座位吗？', '靠过道是 an aisle seat。'),
  ROW('airport-check-in', 10, 'sentence', 'What time does boarding start?', '几点开始登机？', NULL),
  ROW('airport-check-in', 11, 'culture', '提前到达', NULL, '国际航班一般建议提前两到三小时到机场，办理登机和安检都需要时间。'),
  ROW('clothes-shopping', 1, 'word', 'fitting room', '试衣间', 'Where is the fitting room?'),
  ROW('clothes-shopping', 2, 'word', 'try on', '试穿', 'Can I try on this jacket?'),
  ROW('clothes-shopping', 3, 'word', 'size', '尺码', 'What size are you?'),
  ROW('clothes-shopping', 4, 'word', 'discount', '折扣', 'Is there a discount?'),
  ROW('clothes-shopping', 5, 'word', 'refund', '退款', 'Can I get a refund?'),
  ROW('clothes-shopping', 6, 'word', 'cash', '现金', 'Can I pay in cash?'),
  ROW('clothes-shopping', 7, 'sentence', 'I''m looking for a blue shirt.', '我在找一件蓝衬衫。', '只是看看可以说 I''m just looking, thanks.'),
  ROW('clothes-shopping', 8, 'sentence', 'Can I try it on?', '我可以试穿吗？', '多件衣服用 try them on。'),
  ROW('clothes-shopping', 9, 'sentence', 'Do you have this in a medium?', '这件有中号吗？', NULL),
  ROW('clothes-shopping', 10, 'culture', '尺码不同', NULL, '英国、美国和中国的尺码标准不一样，买之前最好试穿，并保留收据以便退换。'),
  ROW('doctor-visit', 1, 'word', 'symptom', '症状', 'What symptoms do you have?'),
  ROW('doctor-visit', 2, 'word', 'sore throat', '喉咙痛', 'I have a sore throat.'),
  ROW('doctor-visit', 3, 'word', 'fever', '发烧', 'I had a fever last night.'),
  ROW('doctor-visit', 4, 'word', 'cough', '咳嗽', 'My cough gets worse at night.'),
  ROW('doctor-visit', 5, 'word', 'allergic', '过敏的', 'I am allergic to penicillin.'),
  ROW('doctor-visit', 6, 'word', 'prescription', '处方', 'Here is your prescription.'),
  ROW('doctor-visit', 7, 'word', 'appointment', '预约', 'I have an appointment at ten.'),
  ROW('doctor-visit', 8, 'word', 'side effect', '副作用', 'Are there any side effects?'),
  ROW('doctor-visit', 9, 'sentence', 'It started three days ago.', '三天前开始的。', '也可以说 I''ve had it for three days.'),
  ROW('doctor-visit', 10, 'sentence', 'I''m allergic to penicillin.', '我对青霉素过敏。', '没有过敏说 I don''t have any allergies.'),
  ROW('doctor-visit', 11, 'sentence', 'How often should I take this medicine?', '这个药多久吃一次？', '回答常见 twice a day（一天两次）。'),
  ROW('doctor-visit', 12, 'culture', '先预约再就诊', NULL, '在英国等国家，一般先预约社区的全科医生（GP），再由 GP 决定是否转到专科。'),
  ROW('doctor-visit', 13, 'culture', '凭处方买药', NULL, '不少药需要医生处方才能在药店购买。'),
  ROW('job-interview', 1, 'word', 'position', '职位', 'I am applying for this position.'),
  ROW('job-interview', 2, 'word', 'degree', '学位', 'I have a degree in marketing.'),
  ROW('job-interview', 3, 'word', 'internship', '实习', 'I did an internship last summer.'),
  ROW('job-interview', 4, 'word', 'responsible for', '负责', 'I was responsible for testing.'),
  ROW('job-interview', 5, 'word', 'strength', '优势', 'My main strength is communication.'),
  ROW('job-interview', 6, 'word', 'deadline', '截止日期', 'We finished before the deadline.'),
  ROW('job-interview', 7, 'word', 'teamwork', '团队合作', 'The project improved my teamwork.'),
  ROW('job-interview', 8, 'word', 'motivated', '有动力的', 'I am motivated to learn new skills.'),
  ROW('job-interview', 9, 'sentence', 'I recently graduated with a degree in computer science.', '我最近毕业，专业是计算机科学。', '还没毕业可以说 I''m in my final year.'),
  ROW('job-interview', 10, 'sentence', 'In my last project, I was responsible for the design.', '在上一个项目里，我负责设计。', '说清楚自己做了什么，而不只是团队做了什么。'),
  ROW('job-interview', 11, 'sentence', 'What does a typical day in this role look like?', '这个岗位日常的工作是怎样的？', '面试最后通常会让你提问。'),
  ROW('job-interview', 12, 'culture', '用具体例子回答', NULL, '英语面试常用 STAR 方法：说明情境、任务、行动和结果，比只说“我很努力”更有说服力。'),
  ROW('job-interview', 13, 'culture', '准备一两个问题', NULL, '面试官问 Do you have any questions? 时，准备好问题能体现你对岗位的兴趣。')
) AS item(code, position, kind, content, meaning, note) ON item.code COLLATE utf8mb4_unicode_ci = n.code;
DROP TEMPORARY TABLE new_preps;
COMMIT;

START TRANSACTION;
CREATE TEMPORARY TABLE new_paths AS
SELECT p.* FROM (VALUES
  ROW('starter-a1', '英语会话起步', 'A1'),
  ROW('outing-a2', '出行与购物', 'A2'),
  ROW('advance-b1', '生活与职场进阶', 'B1')
) AS p(id, title, difficulty)
WHERE NOT EXISTS (SELECT 1 FROM study_paths s WHERE s.id = p.id COLLATE utf8mb4_unicode_ci);
INSERT INTO study_paths(id, title, difficulty, published) SELECT id, title, difficulty, TRUE FROM new_paths;
INSERT INTO study_steps(path_id, step_no, scenario_id)
SELECT n.id, step.step_no, s.id
FROM new_paths n JOIN (VALUES
  ROW('starter-a1', 1, 'coffee-shop-order'),
  ROW('starter-a1', 2, 'asking-directions'),
  ROW('outing-a2', 1, 'airport-check-in'),
  ROW('outing-a2', 2, 'clothes-shopping'),
  ROW('advance-b1', 1, 'doctor-visit'),
  ROW('advance-b1', 2, 'job-interview')
) AS step(path_id, step_no, code) ON step.path_id = n.id JOIN scenarios s ON s.code = step.code COLLATE utf8mb4_unicode_ci;
DROP TEMPORARY TABLE new_paths;
COMMIT;

-- Question bank of the level test. The code identifies a question, so running this again adds nothing.
INSERT INTO level_questions(code, level, prompt, option_a, option_b, option_c, option_d, answer_index, explanation)
VALUES
  ('a1-01', 'A1', 'She ___ from China.', 'is', 'are', 'am', 'be', 0, '主语 she 搭配 is。'),
  ('a1-02', 'A1', 'I ___ coffee every morning.', 'drinks', 'drinking', 'to drink', 'drink', 3, '一般现在时，主语 I 后用动词原形。'),
  ('a1-03', 'A1', 'There ___ two books on the table.', 'is', 'am', 'are', 'be', 2, 'two books 是复数，用 there are。'),
  ('a1-04', 'A1', 'The opposite of "big" is ___.', 'tall', 'small', 'long', 'old', 1, 'big 的反义词是 small。'),
  ('a1-05', 'A1', 'This is my brother. ___ name is Tom.', 'His', 'Her', 'He', 'Him', 0, '名词 name 前用物主代词，男性用 his。'),
  ('a1-06', 'A1', 'We usually have breakfast in the ___.', 'evening', 'night', 'afternoon', 'morning', 3, 'breakfast 是早餐，在 morning 吃。'),
  ('a1-07', 'A1', 'I''m thirsty. I''d like some ___.', 'bread', 'rice', 'water', 'cake', 2, 'thirsty 是口渴，需要喝水。'),
  ('a1-08', 'A1', 'Can you ___ me, please?', 'helps', 'help', 'helping', 'helped', 1, '情态动词 can 后面用动词原形。'),
  ('a1-09', 'A1', '"How are you?" "___"', 'I''m fine, thank you.', 'I''m a student.', 'It''s Monday.', 'Here you are.', 0, 'How are you? 是问候，回答近况。'),
  ('a1-10', 'A1', '"What time is it?" "___"', 'It''s three dollars.', 'It''s on Sunday.', 'It''s very nice.', 'It''s half past three.', 3, '问的是现在几点。'),
  ('a2-01', 'A2', 'I ___ to the cinema last night.', 'go', 'went', 'have gone', 'goes', 1, 'last night 表示过去，用一般过去时。'),
  ('a2-02', 'A2', 'This bag is ___ than that one.', 'cheaper', 'cheap', 'cheapest', 'more cheap', 0, 'than 前用比较级，cheap 的比较级是 cheaper。'),
  ('a2-03', 'A2', 'If it rains tomorrow, we ___ at home.', 'stayed', 'staying', 'have stayed', 'will stay', 3, 'if 从句用一般现在时，主句用 will。'),
  ('a2-04', 'A2', 'She has lived here ___ 2020.', 'for', 'in', 'since', 'during', 2, '现在完成时中，since 后接时间起点。'),
  ('a2-05', 'A2', 'You ___ smoke in the hospital. It isn''t allowed.', 'don''t have to', 'mustn''t', 'needn''t', 'may', 1, 'mustn''t 表示禁止；don''t have to 表示不必。'),
  ('a2-06', 'A2', 'Could I have the ___, please? I''d like to pay.', 'bill', 'menu', 'table', 'fork', 0, '结账时要的是账单 bill。'),
  ('a2-07', 'A2', 'My flight was ___, so I arrived two hours late.', 'booked', 'checked', 'packed', 'delayed', 3, 'delayed 表示延误。'),
  ('a2-08', 'A2', 'I enjoy ___ books in my free time.', 'read', 'to read', 'reading', 'reads', 2, 'enjoy 后接动词的 -ing 形式。'),
  ('a2-09', 'A2', '"Would you like some more tea?" "___"', 'Yes, I like.', 'Yes, please.', 'I''m tea.', 'It''s more.', 1, '接受别人提供的东西时说 Yes, please.'),
  ('a2-10', 'A2', '"How long does it take to get there?" "___"', 'About twenty minutes.', 'Two kilometres.', 'By bus.', 'At ten o''clock.', 0, 'How long does it take 问花费的时间。'),
  ('b1-01', 'B1', 'By the time we arrived, the film ___.', 'has already started', 'already starts', 'had already started', 'will start', 2, '比过去更早发生的事用过去完成时。'),
  ('b1-02', 'B1', 'If I ___ more time, I would learn another language.', 'have', 'had', 'will have', 'would have', 1, '与现在事实相反的假设，if 从句用过去式。'),
  ('b1-03', 'B1', 'The report ___ last week.', 'was finished', 'finished', 'has finished', 'is finishing', 0, '报告是被完成的，过去时间用 was + 过去分词。'),
  ('b1-04', 'B1', 'She asked me where I ___.', 'do live', 'did I live', 'living', 'lived', 3, '间接引语用陈述语序，时态相应变为过去。'),
  ('b1-05', 'B1', 'He''s used to ___ up early.', 'get', 'got', 'getting', 'gets', 2, 'be used to 表示“习惯于”，后接名词或 -ing。'),
  ('b1-06', 'B1', 'The meeting has been ___ until next Monday.', 'cancelled', 'postponed', 'arrived', 'attended', 1, 'postpone … until 表示推迟到。'),
  ('b1-07', 'B1', 'I''m looking forward to ___ from you.', 'hearing', 'hear', 'heard', 'be heard', 0, 'look forward to 中的 to 是介词，后接 -ing。'),
  ('b1-08', 'B1', 'The woman ___ lives next door is a doctor.', 'which', 'whose', 'whom', 'who', 3, '先行词是人，在从句中作主语，用 who。'),
  ('b1-09', 'B1', 'Please ___ this form before you see the doctor.', 'turn off', 'give up', 'fill in', 'look after', 2, 'fill in a form 表示填写表格。'),
  ('b1-10', 'B1', '"I''ve got a terrible headache." "___"', 'Congratulations!', 'You should get some rest.', 'You''re welcome.', 'I''d love to.', 1, '对方不舒服时，给出关心或建议。'),
  ('b2-01', 'B2', 'If I had known about the traffic, I ___ earlier.', 'will leave', 'had left', 'have left', 'would have left', 3, '与过去事实相反的假设，主句用 would have + 过去分词。'),
  ('b2-02', 'B2', 'Hardly ___ the house when it started to rain.', 'we had left', 'we left', 'had we left', 'have we left', 2, 'hardly 放在句首时要倒装：had + 主语 + 过去分词。'),
  ('b2-03', 'B2', 'He denied ___ the window.', 'to break', 'breaking', 'break', 'broke', 1, 'deny 后接动词的 -ing 形式。'),
  ('b2-04', 'B2', 'The project, ___ took two years, was finally completed.', 'which', 'that', 'what', 'it', 0, '非限制性定语从句指物用 which，不用 that。'),
  ('b2-05', 'B2', 'It''s high time we ___ a decision.', 'making', 'have made', 'will make', 'made', 3, 'It''s high time 后面的从句用过去式。'),
  ('b2-06', 'B2', 'The company had to ___ 200 workers because of falling sales.', 'take on', 'look into', 'lay off', 'set up', 2, 'lay off 表示裁员；take on 表示雇用。'),
  ('b2-07', 'B2', 'His explanation was so ___ that nobody could follow it.', 'convincing', 'confusing', 'concise', 'considerate', 1, '没人听得懂，说明解释令人困惑。'),
  ('b2-08', 'B2', 'We need to ___ the cost of training into account.', 'take', 'put', 'bring', 'make', 0, 'take … into account 表示把……考虑在内。'),
  ('b2-09', 'B2', 'She insisted ___ paying for the meal herself.', 'in', 'for', 'at', 'on', 3, 'insist on doing 表示坚持做某事。'),
  ('b2-10', 'B2', '"Would you mind if I opened the window?" "___"', 'Yes, you''re right.', 'No, it isn''t.', 'Not at all. Go ahead.', 'I opened it myself.', 2, 'Would you mind 问是否介意，不介意答 Not at all.')
ON DUPLICATE KEY UPDATE id = level_questions.id;
