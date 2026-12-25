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

-- Two scenarios for C1 and above, with preparation material and a study path. Existing rows are never changed.
INSERT INTO scenarios(code, title, summary, difficulty, topic, place, publish_status)
VALUES
  ('public-debate', '观点辩论', 'Practice defending an opinion and answering the other side in a debate.', 'C1', 'debate', 'library', 'published'),
  ('contract-negotiation', '商务谈判', 'Practice negotiating the terms of a contract with a supplier.', 'C1', 'business', 'interview', 'published')
ON DUPLICATE KEY UPDATE id = scenarios.id;

INSERT INTO scenario_versions(scenario_id, version_no, background, learner_role, ai_role, communication_goal,
  opening_text, rules_json, initial_state_json, completion_rules_json, feedback_policy_json)
SELECT s.id, 1, v.background, v.learner_role, v.ai_role, v.goal, v.opening, CAST(v.rules AS JSON),
  CAST(v.initial_state AS JSON), CAST(v.completion AS JSON),
  JSON_OBJECT('focus', JSON_ARRAY('politeness', 'clarity', 'task_completion'))
FROM scenarios s JOIN (VALUES
  ROW('public-debate', 'The library is holding a debate evening. The motion is that attending university lectures should be optional, and you are speaking in favour of it.', 'Speaker for the motion', 'Speaker against the motion', 'Defend your position, answer the other side and draw a clear conclusion.', 'Good evening, everyone. I''m against tonight''s motion: I think lectures should stay compulsory. But let''s hear your side first. Why should attendance be optional?',
    '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"statedPosition","label":"亮明自己的立场"},{"key":"gaveEvidence","label":"用理由或例子支持"},{"key":"answeredObjection","label":"先让步再反驳"},{"key":"concluded","label":"总结收尾"}],"taskExamples":{"statedPosition":"I would argue that students should decide for themselves whether to attend.","gaveEvidence":"For example, many students work part-time and learn better from recordings.","answeredObjection":"I take your point about discipline, but forcing people to attend does not make them learn.","concluded":"To sum up, optional attendance treats students as responsible adults."},"taskDescriptions":{"statedPosition":"The learner clearly states a position on the motion.","gaveEvidence":"The learner supports the position with a reason, an example or evidence.","answeredObjection":"The learner acknowledges the other side''s argument and then answers it.","concluded":"The learner sums up the argument in a conclusion."},"demoKeywords":{"statedPosition":["i would argue","i''d argue","i believe","in my view","i am convinced","i''m convinced","i firmly"],"gaveEvidence":["for example","for instance","evidence","research","take the case","studies"],"answeredObjection":["i take your point","i see your point","that may be true","you have a point","admittedly","granted"],"concluded":["to sum up","in conclusion","to conclude","all things considered","ultimately"]}}',
    '{"taskProgress":{"statedPosition":false,"gaveEvidence":false,"answeredObjection":false,"concluded":false},"facts":{},"completionStatus":"in_progress"}',
    '{"requiredFlags":["statedPosition","gaveEvidence","answeredObjection","concluded"],"maxExtraTurns":2}'),
  ROW('contract-negotiation', 'Your company wants to renew a contract with its main supplier, but the new price is fifteen per cent higher. You are meeting the sales director to find a solution.', 'Purchasing manager', 'Supplier''s sales director', 'Reach an agreement that works for both companies.', 'It''s good to see you again. I take it you''ve had a chance to look at our new proposal. What are your thoughts?',
    '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"raisedConcern","label":"说出对涨价的顾虑"},{"key":"askedForReasons","label":"追问涨价原因"},{"key":"madeOffer","label":"有条件地让步"},{"key":"confirmedTerms","label":"确认谈成的条件"}],"taskExamples":{"raisedConcern":"To be frank, we''re concerned about the size of the increase.","askedForReasons":"Could you walk me through the reasons for the new price?","madeOffer":"We could commit to two years, provided that you keep the current price.","confirmedTerms":"So, just to confirm, we''ve agreed on a two-year contract at a five per cent increase."},"taskDescriptions":{"raisedConcern":"The learner politely explains why the new price is a problem.","askedForReasons":"The learner asks the supplier to explain or justify the increase.","madeOffer":"The learner offers something on a condition.","confirmedTerms":"The learner summarises and confirms the terms that were agreed."},"demoKeywords":{"raisedConcern":["concern","higher than","too high","difficult to accept","hard to justify","beyond our budget","steep"],"askedForReasons":["walk me through","reasons for","reason for","what lies behind","how do you justify","what''s behind","could you explain"],"madeOffer":["provided that","in return","in exchange","as long as","on condition","if you could","if you can","if you were"],"confirmedTerms":["just to confirm","we''ve agreed","we have agreed","to recap","to summarise","to summarize","we have a deal"]}}',
    '{"taskProgress":{"raisedConcern":false,"askedForReasons":false,"madeOffer":false,"confirmedTerms":false},"facts":{},"completionStatus":"in_progress"}',
    '{"requiredFlags":["raisedConcern","askedForReasons","madeOffer","confirmedTerms"],"maxExtraTurns":2}')
) AS v(code, background, learner_role, ai_role, goal, opening, rules, initial_state, completion) ON v.code COLLATE utf8mb4_unicode_ci = s.code
ON DUPLICATE KEY UPDATE id = scenario_versions.id;

UPDATE scenarios s JOIN scenario_versions sv ON sv.scenario_id = s.id AND sv.version_no = 1
SET s.current_version_id = sv.id
WHERE s.current_version_id IS NULL AND s.code IN ('public-debate', 'contract-negotiation');

START TRANSACTION;
CREATE TEMPORARY TABLE new_preps AS
SELECT s.id, s.code FROM scenarios s
WHERE s.code IN ('public-debate', 'contract-negotiation')
  AND NOT EXISTS (SELECT 1 FROM scenario_preps p WHERE p.scenario_id = s.id);
INSERT INTO scenario_preps(scenario_id) SELECT id FROM new_preps;
INSERT INTO scenario_prep_items(scenario_id, position, kind, content, meaning, note)
SELECT n.id, item.position, item.kind, item.content, item.meaning, item.note
FROM new_preps n JOIN (VALUES
  ROW('public-debate', 1, 'word', 'motion', '（辩论的）议题', 'Tonight we are debating the motion.'),
  ROW('public-debate', 2, 'word', 'compulsory', '强制的，必须的', 'Attendance is compulsory for first-year students.'),
  ROW('public-debate', 3, 'word', 'outweigh', '超过，比……更重要', 'The benefits outweigh the costs.'),
  ROW('public-debate', 4, 'word', 'flawed', '有缺陷的，站不住脚的', 'That argument is deeply flawed.'),
  ROW('public-debate', 5, 'word', 'counterproductive', '适得其反的', 'Strict rules can be counterproductive.'),
  ROW('public-debate', 6, 'word', 'admittedly', '诚然', 'Admittedly, some students need more structure.'),
  ROW('public-debate', 7, 'word', 'evidence', '证据', 'There is little evidence to support that claim.'),
  ROW('public-debate', 8, 'word', 'assumption', '假设，想当然的看法', 'That rests on the assumption that students are lazy.'),
  ROW('public-debate', 9, 'sentence', 'I would argue that students should decide for themselves.', '我认为应该由学生自己决定。', 'I would argue that… 比 I think… 更正式，也更有分量。'),
  ROW('public-debate', 10, 'sentence', 'I take your point, but I don''t think it follows.', '我明白你的意思，但我不认为能得出这个结论。', '先承认，再反驳，语气更有说服力。'),
  ROW('public-debate', 11, 'sentence', 'To sum up, the advantages far outweigh the drawbacks.', '总之，利远大于弊。', 'far 用来加强语气。'),
  ROW('public-debate', 12, 'culture', '对事不对人', NULL, '英语辩论中反驳的是观点。常说 That argument overlooks…，而不说 You are wrong。'),
  ROW('public-debate', 13, 'culture', '先让步，再反驳', NULL, '先说 Admittedly 或 I take your point，表示你认真听了，后面的反驳会更有力。'),
  ROW('contract-negotiation', 1, 'word', 'renew', '续签', 'We would like to renew the contract.'),
  ROW('contract-negotiation', 2, 'word', 'supplier', '供应商', 'They have been our supplier for years.'),
  ROW('contract-negotiation', 3, 'word', 'terms', '条款，条件', 'We are happy with most of the terms.'),
  ROW('contract-negotiation', 4, 'word', 'compromise', '妥协，折中', 'Both sides had to compromise.'),
  ROW('contract-negotiation', 5, 'word', 'commit to', '承诺，保证做', 'We can commit to a larger order.'),
  ROW('contract-negotiation', 6, 'word', 'provided that', '前提是，只要', 'We will sign today, provided that delivery is free.'),
  ROW('contract-negotiation', 7, 'word', 'steep', '（涨幅）过大的', 'Fifteen per cent is a steep increase.'),
  ROW('contract-negotiation', 8, 'word', 'mutually beneficial', '互惠互利的', 'We want a mutually beneficial agreement.'),
  ROW('contract-negotiation', 9, 'sentence', 'To be frank, we''re concerned about the size of the increase.', '坦率地说，我们对涨幅有些担心。', '用 concerned 说出顾虑，比 It is too expensive 委婉。'),
  ROW('contract-negotiation', 10, 'sentence', 'We could commit to two years, provided that you keep the current price.', '只要贵方维持现价，我们可以签两年。', '让步时带上条件：We could…, provided that…'),
  ROW('contract-negotiation', 11, 'sentence', 'So, just to confirm, we''ve agreed on a two-year contract.', '那么确认一下，我们谈妥了两年的合同。', '结束前复述条件，避免误会。'),
  ROW('contract-negotiation', 12, 'culture', '委婉表达拒绝', NULL, '英语商务场合很少直接说 No，常说 I am afraid that would be difficult for us，意思其实是不行。'),
  ROW('contract-negotiation', 13, 'culture', '先寒暄，再谈价格', NULL, '多数英语国家的商务会面会先简单寒暄，再进入正题；谈完后通常会用邮件把结论写下来。')
) AS item(code, position, kind, content, meaning, note) ON item.code COLLATE utf8mb4_unicode_ci = n.code;
DROP TEMPORARY TABLE new_preps;
COMMIT;

START TRANSACTION;
CREATE TEMPORARY TABLE new_paths AS
SELECT p.* FROM (VALUES
  ROW('mastery-c1', '深度表达', 'C1')
) AS p(id, title, difficulty)
WHERE NOT EXISTS (SELECT 1 FROM study_paths s WHERE s.id = p.id COLLATE utf8mb4_unicode_ci);
INSERT INTO study_paths(id, title, difficulty, published) SELECT id, title, difficulty, TRUE FROM new_paths;
INSERT INTO study_steps(path_id, step_no, scenario_id)
SELECT n.id, step.step_no, s.id
FROM new_paths n JOIN (VALUES
  ROW('mastery-c1', 1, 'public-debate'),
  ROW('mastery-c1', 2, 'contract-negotiation')
) AS step(path_id, step_no, code) ON step.path_id = n.id JOIN scenarios s ON s.code = step.code COLLATE utf8mb4_unicode_ci;
DROP TEMPORARY TABLE new_paths;
COMMIT;

-- Question bank of the level test. The code identifies a question, so running this again adds nothing.
INSERT INTO level_questions(code, level, prompt, option_a, option_b, option_c, option_d, answer_index, explanation)
VALUES
  ('a1-01', 'A1', 'She ___ from China.', 'is', 'are', 'am', 'be', 0, '主语 she 搭配 is。'),
  ('a1-02', 'A1', 'I ___ coffee every morning.', 'drinks', 'drinking', 'to drink', 'drink', 3, '一般现在时，主语 I 后用动词原形。'),
  ('a1-03', 'A1', 'There ___ two books on the table.', 'is', 'am', 'are', 'be', 2, 'two books 是复数，用 there are。'),
  ('a1-05', 'A1', 'This is my brother. ___ name is Tom.', 'His', 'Her', 'He', 'Him', 0, '名词 name 前用物主代词，男性用 his。'),
  ('a1-07', 'A1', 'I''m thirsty. I''d like some ___.', 'bread', 'rice', 'water', 'cake', 2, 'thirsty 是口渴，需要喝水。'),
  ('a1-09', 'A1', '"How are you?" "___"', 'I''m fine, thank you.', 'I''m a student.', 'It''s Monday.', 'Here you are.', 0, 'How are you? 是问候，回答近况。'),
  ('a1-10', 'A1', '"What time is it?" "___"', 'It''s three dollars.', 'It''s on Sunday.', 'It''s very nice.', 'It''s half past three.', 3, '问的是现在几点。'),
  ('a2-01', 'A2', 'I ___ to the cinema last night.', 'go', 'went', 'have gone', 'goes', 1, 'last night 表示过去，用一般过去时。'),
  ('a2-02', 'A2', 'This bag is ___ than that one.', 'cheaper', 'cheap', 'cheapest', 'more cheap', 0, 'than 前用比较级，cheap 的比较级是 cheaper。'),
  ('a2-03', 'A2', 'If it rains tomorrow, we ___ at home.', 'stayed', 'staying', 'have stayed', 'will stay', 3, 'if 从句用一般现在时，主句用 will。'),
  ('a2-04', 'A2', 'She has lived here ___ 2020.', 'for', 'in', 'since', 'during', 2, '现在完成时中，since 后接时间起点。'),
  ('a2-05', 'A2', 'You ___ smoke in the hospital. It isn''t allowed.', 'don''t have to', 'mustn''t', 'needn''t', 'may', 1, 'mustn''t 表示禁止；don''t have to 表示不必。'),
  ('a2-06', 'A2', 'Could I have the ___, please? I''d like to pay.', 'bill', 'menu', 'table', 'fork', 0, '结账时要的是账单 bill。'),
  ('a2-07', 'A2', 'My flight was ___, so I arrived two hours late.', 'booked', 'checked', 'packed', 'delayed', 3, 'delayed 表示延误。'),
  ('a2-10', 'A2', '"How long does it take to get there?" "___"', 'About twenty minutes.', 'Two kilometres.', 'By bus.', 'At ten o''clock.', 0, 'How long does it take 问花费的时间。'),
  ('b1-01', 'B1', 'By the time we arrived, the film ___.', 'has already started', 'already starts', 'had already started', 'will start', 2, '比过去更早发生的事用过去完成时。'),
  ('b1-02', 'B1', 'If I ___ more time, I would learn another language.', 'have', 'had', 'will have', 'would have', 1, '与现在事实相反的假设，if 从句用过去式。'),
  ('b1-03', 'B1', 'The report ___ last week.', 'was finished', 'finished', 'has finished', 'is finishing', 0, '报告是被完成的，过去时间用 was + 过去分词。'),
  ('b1-04', 'B1', 'She asked me where I ___.', 'do live', 'did I live', 'living', 'lived', 3, '间接引语用陈述语序，时态相应变为过去。'),
  ('b1-06', 'B1', 'The meeting has been ___ until next Monday.', 'cancelled', 'postponed', 'arrived', 'attended', 1, 'postpone … until 表示推迟到。'),
  ('b1-09', 'B1', 'Please ___ this form before you see the doctor.', 'turn off', 'give up', 'fill in', 'look after', 2, 'fill in a form 表示填写表格。'),
  ('b1-10', 'B1', '"I''ve got a terrible headache." "___"', 'Congratulations!', 'You should get some rest.', 'You''re welcome.', 'I''d love to.', 1, '对方不舒服时，给出关心或建议。'),
  ('b2-01', 'B2', 'If I had known about the traffic, I ___ earlier.', 'will leave', 'had left', 'have left', 'would have left', 3, '与过去事实相反的假设，主句用 would have + 过去分词。'),
  ('b2-04', 'B2', 'The project, ___ took two years, was finally completed.', 'which', 'that', 'what', 'it', 0, '非限制性定语从句指物用 which，不用 that。'),
  ('b2-06', 'B2', 'The company had to ___ 200 workers because of falling sales.', 'take on', 'look into', 'lay off', 'set up', 2, 'lay off 表示裁员；take on 表示雇用。'),
  ('b2-07', 'B2', 'His explanation was so ___ that nobody could follow it.', 'convincing', 'confusing', 'concise', 'considerate', 1, '没人听得懂，说明解释令人困惑。'),
  ('b2-10', 'B2', '"Would you mind if I opened the window?" "___"', 'Yes, you''re right.', 'No, it isn''t.', 'Not at all. Go ahead.', 'I opened it myself.', 2, 'Would you mind 问是否介意，不介意答 Not at all.'),
  ('a1-11', 'A1', '"Is this your pen?" "No, it isn''t. ___ is blue."', 'My', 'Me', 'Mine', 'I', 2, 'mine 相当于 my pen，后面不用再接名词。'),
  ('a1-12', 'A1', 'My sister ___ like fish, so she has chicken.', 'don''t', 'isn''t', 'doesn''t', 'not', 2, '主语是第三人称单数，否定用 doesn''t + 动词原形。'),
  ('a1-13', 'A1', '"___ do you live?" "In a small town near the sea."', 'What', 'When', 'Who', 'Where', 3, '回答的是地点，所以用 where 提问。'),
  ('a2-11', 'A2', 'We need to hurry. There isn''t ___ time before the train leaves.', 'many', 'few', 'lots', 'much', 3, 'time 在这里不可数，否定句中用 much。'),
  ('a2-12', 'A2', 'I ___ dinner when you called, so I didn''t hear the phone.', 'cook', 'was cooking', 'have cooked', 'am cooking', 1, '过去某一刻正在做的事用过去进行时。'),
  ('b1-11', 'B1', 'I''d rather ___ at home tonight. I''m too tired to go out.', 'staying', 'to stay', 'stayed', 'stay', 3, 'would rather 后接动词原形，表示“宁愿”。'),
  ('b1-12', 'B1', 'The shop gave me my money back because the jacket was ___.', 'faulty', 'careful', 'local', 'polite', 0, 'faulty 表示有毛病的，是退款的原因。'),
  ('b1-13', 'B1', 'The train was cancelled. ___, we managed to get there on time by bus.', 'Because', 'Although', 'Unless', 'However', 3, 'however 可以单独放在句首，后面加逗号，表示转折。'),
  ('b2-11', 'B2', 'She speaks so softly that I can barely ___ what she''s saying.', 'make up', 'make out', 'turn out', 'set out', 1, 'make out 表示勉强听清或看清。'),
  ('b2-12', 'B2', 'The new policy has been widely criticised, and ___ so: it simply does not work.', 'nearly', 'rightly', 'hardly', 'lately', 1, 'and rightly so 表示“而且批评得有道理”。'),
  ('b2-13', 'B2', 'You ___ have told me earlier. Now it''s too late to change the booking.', 'need', 'would', 'should', 'can', 2, 'should have done 表示本该做却没有做。'),
  ('b2-14', 'B2', 'The results were disappointing. ___, the team decided to carry on with the experiment.', 'Therefore', 'Likewise', 'Nevertheless', 'Otherwise', 2, '结果令人失望却仍然继续，用表示让步的 nevertheless。'),
  ('b2-15', 'B2', 'There is little ___ of the two sides reaching an agreement this week.', 'prospect', 'suspect', 'aspect', 'respect', 0, 'little prospect of … 表示“……的希望不大”。'),
  ('c1-01', 'C1', 'Hardly ___ sat down when the fire alarm went off.', 'we had', 'had we', 'did we', 'we have', 1, 'hardly 放在句首时要倒装：hardly had we done … when …。'),
  ('c1-02', 'C1', 'Under no circumstances ___ this door be left open.', 'it should', 'should', 'does', 'has', 1, '否定短语放在句首，后面用倒装：should + 主语 + 动词原形。'),
  ('c1-03', 'C1', 'She has a ___ for remembering names; she never forgets one.', 'habit', 'trend', 'knack', 'custom', 2, 'have a knack for … 表示天生擅长做某事。'),
  ('c1-04', 'C1', 'The minister''s answer was deliberately ___, leaving everyone unsure of what she meant.', 'blunt', 'concise', 'candid', 'vague', 3, '让大家弄不清意思，说明回答含糊，用 vague。'),
  ('c1-05', 'C1', 'The new evidence ___ doubt on the original findings.', 'casts', 'puts', 'makes', 'drops', 0, 'cast doubt on 是固定搭配，表示使人怀疑。'),
  ('c1-06', 'C1', 'He was ___ to admit that he had made a mistake, but eventually he did.', 'eager', 'reluctant', 'likely', 'bound', 1, 'but eventually 说明他起初不愿意，用 reluctant。'),
  ('c1-07', 'C1', 'Not ___ did they miss the deadline, but they also went over budget.', 'until', 'only', 'once', 'even', 1, 'not only … but also … 中，not only 放在句首时用倒装。'),
  ('c1-08', 'C1', 'The restaurant isn''t cheap, ___, but the food is worth every penny.', 'allegedly', 'accordingly', 'admittedly', 'subsequently', 2, 'admittedly 表示“诚然”，先承认缺点再转折。'),
  ('c1-09', 'C1', 'If it hadn''t been ___ your advice, I would have given up long ago.', 'by', 'with', 'to', 'for', 3, 'if it hadn''t been for … 表示“要不是因为……”。'),
  ('c1-10', 'C1', 'The plan looks good on paper; whether it will work in ___ is another matter.', 'practice', 'exercise', 'process', 'result', 0, 'on paper 和 in practice 相对，表示理论上与实际上。')
ON DUPLICATE KEY UPDATE id = level_questions.id;

-- Texts of the level test. In a cloze text [1] to [5] mark the gaps; in a dialogue W and M are the speakers.
INSERT INTO level_passages(code, level, kind, body)
VALUES
  ('a1-c1', 'A1', 'cloze', 'Hi! My name [1] Maria and I''m from Spain. I live in London [2] my husband and two children. We have a small flat near the park. I work in a hospital, and I go to work [3] bus every day. In the evening I cook dinner and my husband [4] the dishes. On Sundays we don''t work, so we often go to the park and [5] football with the children.'),
  ('a1-c2', 'A1', 'cloze', 'Dear Sam, I''m on holiday in Rome. The weather [1] hot and sunny today. My hotel is old, [2] it is very beautiful. There [3] a lot of good restaurants near here. I usually eat pizza for lunch because I [4] it! Tomorrow I want to [5] a museum. See you soon, Lucy'),
  ('a1-c3', 'A1', 'cloze', 'Our English class starts [1] nine o''clock. There are twelve [2] in the class. Our teacher is Mr Brown. [3] is very friendly. We read, write and talk in every lesson. We can''t use our phones in class, but we [4] use a dictionary. After class, some of us go to the café and [5] coffee together.'),
  ('a2-c1', 'A2', 'cloze', 'Last weekend I went camping with three friends. On Saturday morning we [1] the bus to the mountains. When we arrived, it was [2] heavily, so we waited in a small café. In the afternoon the weather got [3], and we walked to a lake. It was the most beautiful place I [4] ever seen. We were very tired that night, but nobody could sleep because it was [5] cold.'),
  ('a2-c2', 'A2', 'cloze', 'Hi Ben, Thanks for your message. I''m sorry I [1] come to your party last Friday. I had to look [2] my little brother because my parents were at work. How was it? I [3] bought you a present, and I''ll give it to you [4] we meet next week. Would you like to go to the cinema on Saturday? There''s a new film that everyone is talking [5]. Let me know! Anna'),
  ('a2-c3', 'A2', 'cloze', 'The city library moved to a new building last month. It is much [1] than the old one and has a café on the ground floor. You can borrow [2] to eight books at the same time, but you [3] bring them back within three weeks. If you are late, you will [4] to pay a small fee. The library is open every day [5] Sunday.'),
  ('b1-c1', 'B1', 'cloze', 'When I moved to a new city for work, I didn''t know [1]. For the first few weeks I spent every evening alone in my flat. Then a colleague suggested [2] a running club. I had never been very sporty, so I was nervous about it. [3], everyone was friendly, and nobody cared how fast I was. I''ve been a member [4] two years now, and I''ve made some of my closest friends there. If I hadn''t said yes that day, I [5] probably still be watching TV on my own.'),
  ('b1-c2', 'B1', 'cloze', 'Working from home has become common, but it doesn''t [1] everyone. Some people enjoy having more time because they no longer [2] to travel to the office. Others find it hard to separate work [3] free time, and end up working longer hours. Experts recommend [4] a regular timetable and taking proper breaks. It also helps to have a place in your home which [5] only for work.'),
  ('b1-c3', 'B1', 'cloze', 'Our neighbours'' dog, Rusty, disappeared on Monday. They looked for him everywhere and put up posters around the area, but [1] had seen him. By Thursday they had almost given up [2]. That evening, they were having dinner when they [3] a noise at the door. It was Rusty, hungry and dirty [4] not hurt. Since then, the family [5] the garden gate locked.'),
  ('b2-c1', 'B2', 'cloze', 'Few inventions have changed daily life as quickly as the smartphone. [1] it was originally designed for making calls, most people now use it for almost everything else. Critics argue that constant notifications make it harder to concentrate, and several studies appear to [2] this view. Others point [3] that the same devices have given millions of people access to education and banking for the first time. [4] the truth may be, it seems unlikely that we will ever go back. The question is not [5] we should use smartphones, but how.'),
  ('b2-c2', 'B2', 'cloze', 'The museum''s decision to remove entry charges was a gamble, but it has clearly [1] off. Visitor numbers have risen by forty per cent, and income from the shop and café has more than made up [2] the loss in ticket sales. What surprised the directors most was [3] many young people started to come regularly. [4] from being an expensive mistake, the policy is now being copied elsewhere. Smaller museums, however, may find it harder, as they are more [5] on ticket sales.'),
  ('b2-c3', 'B2', 'cloze', 'Most of us like to think we make decisions rationally, but research suggests [1]. In one experiment, shoppers were offered either six kinds of jam or twenty-four. The larger display attracted more attention, yet people were far [2] likely to buy anything from it. Faced [3] too many options, they simply walked away. The researchers concluded that choice, [4] desirable, can become a burden. This does not mean we should always have fewer options, but it does [5] why a short menu can be such a relief.'),
  ('a1-n1', 'A1', 'notice', 'CAFÉ\nOpen 8 am – 4 pm\nClosed on Mondays'),
  ('a1-n2', 'A1', 'notice', 'Hi Tom,\nI''m at the supermarket. We don''t have any milk, so I''m getting some. Do we need eggs, too?\nKate'),
  ('a1-n3', 'A1', 'notice', 'SWIMMING POOL\nChildren under 10 must swim with an adult.'),
  ('a1-n4', 'A1', 'notice', 'FOR SALE\nBlue bicycle, two years old, £40.\nCall Ben after 6 pm.'),
  ('a2-n1', 'A2', 'notice', 'The lift is out of order.\nPlease use the stairs at the back of the building.'),
  ('a2-n2', 'A2', 'notice', 'Hi Mia,\nThe meeting is now at 3 instead of 2, but in the same room. Could you tell Josh? I can''t reach him.\nPaul'),
  ('a2-n3', 'A2', 'notice', 'SUMMER SALE\nBuy two T-shirts and get the third one free.\nThis week only.'),
  ('a2-n4', 'A2', 'notice', 'LIBRARY\nPlease return all books by 30 June.\nThe library will be closed in July.'),
  ('b1-n1', 'B1', 'notice', 'Passengers who have checked in online and have only hand luggage may go directly to security.'),
  ('b1-n2', 'B1', 'notice', 'Dear Ms Lee,\nThank you for your order. The lamp you chose is out of stock at the moment. We expect a new delivery in ten days. If you would prefer not to wait, we can refund your money.'),
  ('b1-n3', 'B1', 'notice', 'Hi Dan,\nI know I said I''d drive on Saturday, but my car''s still at the garage. Would you mind taking yours? I''ll pay for the petrol.\nRob'),
  ('b1-n4', 'B1', 'notice', 'Employees who wish to take leave in August should apply by 1 June. Later requests will only be considered if enough staff are available.'),
  ('b2-n1', 'B2', 'notice', 'While we make every effort to keep the information on this site up to date, we accept no responsibility for any loss resulting from its use.'),
  ('b2-n2', 'B2', 'notice', 'The plot is hardly original, and you can see the ending coming a mile off. Still, the two leads are so watchable that I barely noticed the time passing.'),
  ('b2-n3', 'B2', 'notice', 'Thank you for your proposal. It was well received by the committee, although some concerns were raised about the budget. We would be happy to look at it again once these have been addressed.'),
  ('b2-n4', 'B2', 'notice', 'Far from being a sign of laziness, letting your mind wander may be what allows the brain to connect ideas. The trouble is that we so rarely give it the chance.'),
  ('a1-d1', 'A1', 'dialogue', 'M: A coffee and a piece of cake, please.\nW: The coffee is two pounds and the cake is three.\nM: So that''s five pounds. Here you are.'),
  ('a1-d2', 'A1', 'dialogue', 'M: Excuse me, is the bank near the station?\nW: No, it isn''t. Go past the school. The bank is next to the post office.\nM: Thank you.'),
  ('a1-d3', 'A1', 'dialogue', 'W: What time does the film start?\nM: At half past seven.\nW: Let''s meet at seven, then.\nM: Good idea.'),
  ('a1-d4', 'A1', 'dialogue', 'M: Do you want to play tennis on Saturday?\nW: Sorry, I work on Saturday. What about Sunday?\nM: Great. Sunday is fine.'),
  ('a1-d5', 'A1', 'dialogue', 'W: Is that your brother in the photo?\nM: No, that''s my friend Leo. My brother is the tall man with the hat.'),
  ('a1-d6', 'A1', 'dialogue', 'M: What would you like to drink?\nW: Do you have any orange juice?\nM: Sorry, no. We have water, tea and coffee.\nW: Tea, please.'),
  ('a2-d1', 'A2', 'dialogue', 'W: How did you get here? The trains aren''t running today.\nM: I know. I wanted to take a taxi, but it was too expensive, so I came by bus.'),
  ('a2-d2', 'A2', 'dialogue', 'M: Good evening. I booked a table for four people.\nW: Yes, Mr Hill, for eight o''clock.\nM: I''m sorry, but one of my friends is ill, so there''ll only be three of us.\nW: That''s no problem.'),
  ('a2-d3', 'A2', 'dialogue', 'W: I''m looking for a present for my dad.\nM: What about this book?\nW: He never reads.\nM: How about a scarf?\nW: He''s got lots of scarves. I think I''ll get him that mug.'),
  ('a2-d4', 'A2', 'dialogue', 'M: You look tired, Emma.\nW: I am. My neighbours had a party, and the music was really loud.\nM: Until late?\nW: Until three in the morning!'),
  ('a2-d5', 'A2', 'dialogue', 'M: Hello. I have an appointment with Dr Park tomorrow, but I have to work. Can I come on Thursday instead?\nW: Thursday''s full, I''m afraid. Is Friday at nine OK?\nM: Perfect.'),
  ('a2-d6', 'A2', 'dialogue', 'M: How was your holiday in Greece?\nW: The food was wonderful and the people were really kind.\nM: And the hotel?\nW: Well, the room was nice, but it was a long way from the beach.'),
  ('b1-d1', 'B1', 'dialogue', 'W: Have you finished the report?\nM: Almost. I''ve written everything, but I still have to check the figures with Sandra, and she''s out until tomorrow.\nW: OK, as long as I get it before Friday''s meeting.'),
  ('b1-d2', 'B1', 'dialogue', 'M: I''m thinking of selling my car.\nW: Really? Don''t you need it for work?\nM: I work from home most days now, and parking costs a fortune. I can always rent one when I need it.'),
  ('b1-d3', 'B1', 'dialogue', 'W: I bought these headphones last week and they''ve stopped working.\nM: I''m sorry about that. We can repair them, or give you a new pair today.\nW: I need them for a trip tomorrow, so I''ll take the new pair, please.'),
  ('b1-d4', 'B1', 'dialogue', 'M: Shall we go to that new Italian place tonight?\nW: I was looking forward to staying in, to be honest. I''ve been out every night this week.\nM: Fair enough. I''ll cook something, then.\nW: Lovely.'),
  ('b1-d5', 'B1', 'dialogue', 'W: You speak Spanish really well. Did you study it at university?\nM: No, I did history. But I spent a year working on a farm in Chile, and nobody there spoke English, so I had no choice!'),
  ('b1-d6', 'B1', 'dialogue', 'M: The forecast says it''ll rain all weekend. Should we cancel the barbecue?\nW: That would be a shame. We''ve already bought the food. Why don''t we ask Tim if we can use his garage?\nM: Good thinking. I''ll call him now.'),
  ('b2-d1', 'B2', 'dialogue', 'W: So, what did you make of the new manager''s presentation?\nM: Well, I can''t fault her enthusiasm.\nW: But?\nM: Let''s just say I''d have liked a few more facts and a few fewer slogans.'),
  ('b2-d2', 'B2', 'dialogue', 'M: I hear you turned down the job in Geneva. Wasn''t the salary good enough?\nW: It was tempting, actually. But my daughter''s just settled into school, and I couldn''t bring myself to uproot her again.'),
  ('b2-d3', 'B2', 'dialogue', 'W: The council wants to close the road to traffic at weekends.\nM: The shopkeepers must be furious.\nW: You''d think so, but most of them are all for it. They reckon people will stay longer. It''s the residents who are up in arms, because of the parking.'),
  ('b2-d4', 'B2', 'dialogue', 'M: Did you manage to get your money back from the travel company?\nW: Eventually. I got nowhere on the phone, so I posted a review online, and within an hour someone had rung me.\nM: Funny how that works.'),
  ('b2-d5', 'B2', 'dialogue', 'W: Are you still planning to run the marathon?\nM: I was all set to, but my knee''s been playing up again. The physio says I''d get away with a half, provided I take it easy.\nW: So that''s the plan?\nM: That''s the plan.'),
  ('b2-d6', 'B2', 'dialogue', 'M: I finally read that novel you lent me.\nW: And?\nM: I nearly gave up after fifty pages. But once I''d got used to the way it was written, I couldn''t put it down.'),
  ('c1-c1', 'C1', 'cloze', 'It is tempting to assume that progress in science comes from sudden flashes of genius. [1] rarely is this the case. Most discoveries are the [2] of years of patient work, much of it unrecorded. Failed experiments, which are all [3] often forgotten, can point researchers in a more promising direction. The trouble is that journals prefer good news, so different teams may repeat the same mistake without ever being [4] of it. Some scientists are now calling for an open archive of failures, [5] the grounds that knowing what does not work is valuable in itself.'),
  ('c1-c2', 'C1', 'cloze', 'Few people would [1] issue with the idea that cities need more trees. They cool the streets, absorb rainwater and, [2] to a growing body of research, even improve our mood. Planting them, however, is the easy part. Unless young trees are watered and protected for several years, a large [3] of them will die, and the money will have been spent in [4]. This is why some councils now ask residents to adopt a tree outside their home. The scheme costs next to [5], and people tend to look after what they regard as their own.'),
  ('c1-c3', 'C1', 'cloze', 'Do photographs help us remember, or do they do the remembering for us? In one study, museum visitors were asked to photograph some objects and simply look at [1]. The next day they recalled fewer details of what they had photographed, as [2] the camera had relieved them of the need to pay attention. Later work has painted a more complicated picture. When people zoomed in on part of an object, the effect disappeared, which suggests that what [3] is not the camera but the way we use it. Seen in this [4], taking pictures need not spoil an experience. It may even sharpen it, [5] we stop to think about what we are looking at.'),
  ('c1-n1', 'C1', 'notice', 'Contributions to the discussion are welcome, but the editors reserve the right to shorten or decline comments without giving reasons.'),
  ('c1-n2', 'C1', 'notice', 'Her latest novel has all the wit we have come to expect, yet I could not shake off the feeling that she was going through the motions. One hopes she will take a risk next time.'),
  ('c1-n3', 'C1', 'notice', 'I appreciate that everyone is stretched at the moment, and I would not ask if there were any alternative. Would anyone be prepared to take on the Harris account until the end of the month?'),
  ('c1-n4', 'C1', 'notice', 'The findings are intriguing, but with a sample of only forty volunteers, all of them students, it would be premature to read too much into them.'),
  ('c1-d1', 'C1', 'dialogue', 'W: How did the pitch go?\nM: Put it this way: they didn''t throw us out.\nW: That bad?\nM: They nodded politely and said they''d be in touch. You know what that means.'),
  ('c1-d2', 'C1', 'dialogue', 'M: You''ve been very quiet about the merger.\nW: Have I? I suppose I''m keeping an open mind until we see the figures.\nM: So you''re not against it?\nW: I''m not for it, either.'),
  ('c1-d3', 'C1', 'dialogue', 'W: I thought Daniel was going to lead the project.\nM: So did Daniel. Then they brought in someone from outside at the last minute.\nW: How''s he taking it?\nM: He''s putting a brave face on it.'),
  ('c1-d4', 'C1', 'dialogue', 'M: The landlord''s finally agreed to fix the heating.\nW: At last! What did it take?\nM: I mentioned, in passing, that I''d been reading up on tenants'' rights.\nW: Very subtle.'),
  ('c1-d5', 'C1', 'dialogue', 'W: Your talk was excellent. I just wonder whether the middle section needed quite so many examples.\nM: You mean it dragged.\nW: I mean the rest was so good that you could afford to lose a few.\nM: Point taken.'),
  ('c1-d6', 'C1', 'dialogue', 'M: Are you going to take them up on the offer?\nW: On paper I''d be mad not to. Twice the budget, my own team.\nM: I sense a ''but'' coming.\nW: I''d be giving up the one thing I love about this job, which is actually doing the work.')
ON DUPLICATE KEY UPDATE id = level_passages.id;

INSERT INTO level_questions(code, level, passage_id, prompt, option_a, option_b, option_c, option_d, answer_index, explanation)
SELECT q.code, q.level, p.id, q.prompt, q.option_a, q.option_b, q.option_c, q.option_d, q.answer_index, q.explanation
FROM (VALUES
  ROW('a1-c1-1', 'A1', 'a1-c1', 'Gap 1', 'is', 'are', 'am', 'be', 0, 'my name 是单数，用 is。'),
  ROW('a1-c1-2', 'A1', 'a1-c1', 'Gap 2', 'at', 'to', 'with', 'of', 2, '和某人一起住用 live with。'),
  ROW('a1-c1-3', 'A1', 'a1-c1', 'Gap 3', 'on', 'by', 'in', 'with', 1, '乘坐交通工具用 by bus，中间不加冠词。'),
  ROW('a1-c1-4', 'A1', 'a1-c1', 'Gap 4', 'wash', 'washing', 'to wash', 'washes', 3, '主语 my husband 是第三人称单数，动词加 -es。'),
  ROW('a1-c1-5', 'A1', 'a1-c1', 'Gap 5', 'play', 'make', 'do', 'go', 0, '踢足球用 play football。'),
  ROW('a1-c2-1', 'A1', 'a1-c2', 'Gap 1', 'are', 'is', 'has', 'does', 1, 'weather 不可数，用 is。'),
  ROW('a1-c2-2', 'A1', 'a1-c2', 'Gap 2', 'but', 'or', 'if', 'because', 0, '“旧”和“漂亮”是转折关系，用 but。'),
  ROW('a1-c2-3', 'A1', 'a1-c2', 'Gap 3', 'is', 'be', 'have', 'are', 3, 'restaurants 是复数，用 there are。'),
  ROW('a1-c2-4', 'A1', 'a1-c2', 'Gap 4', 'loves', 'love', 'loving', 'to love', 1, '主语是 I，一般现在时用动词原形。'),
  ROW('a1-c2-5', 'A1', 'a1-c2', 'Gap 5', 'visits', 'visiting', 'visit', 'visited', 2, 'want to 后面接动词原形。'),
  ROW('a1-c3-1', 'A1', 'a1-c3', 'Gap 1', 'on', 'in', 'to', 'at', 3, '具体的钟点前用 at。'),
  ROW('a1-c3-2', 'A1', 'a1-c3', 'Gap 2', 'student', 'a student', 'student''s', 'students', 3, 'twelve 后面用复数名词。'),
  ROW('a1-c3-3', 'A1', 'a1-c3', 'Gap 3', 'His', 'Him', 'It', 'He', 3, 'Mr Brown 是男性，作主语用 he。'),
  ROW('a1-c3-4', 'A1', 'a1-c3', 'Gap 4', 'can', 'are', 'have', 'be', 0, '和前面的 can''t 相对，表示允许用 can。'),
  ROW('a1-c3-5', 'A1', 'a1-c3', 'Gap 5', 'drink', 'drinks', 'drinking', 'to drink', 0, '与 go 并列，主语是复数，用动词原形。'),
  ROW('a2-c1-1', 'A2', 'a2-c1', 'Gap 1', 'went', 'travelled', 'caught', 'walked', 2, '赶上、乘坐公共汽车用 catch the bus。'),
  ROW('a2-c1-2', 'A2', 'a2-c1', 'Gap 2', 'raining', 'rained', 'rain', 'rainy', 0, 'it was raining 表示当时正在下雨。'),
  ROW('a2-c1-3', 'A2', 'a2-c1', 'Gap 3', 'best', 'better', 'well', 'more', 1, '天气好转用 get better。'),
  ROW('a2-c1-4', 'A2', 'a2-c1', 'Gap 4', 'had', 'have', 'was', 'did', 0, '主句是过去时，“见过的”用过去完成时 had seen。'),
  ROW('a2-c1-5', 'A2', 'a2-c1', 'Gap 5', 'enough', 'too', 'much', 'many', 1, 'too cold 表示“太冷了”；enough 要放在形容词后面。'),
  ROW('a2-c2-1', 'A2', 'a2-c2', 'Gap 1', 'can''t', 'mustn''t', 'couldn''t', 'don''t', 2, 'last Friday 是过去，“没能”用 couldn''t。'),
  ROW('a2-c2-2', 'A2', 'a2-c2', 'Gap 2', 'like', 'after', 'out', 'up', 1, 'look after 表示照顾。'),
  ROW('a2-c2-3', 'A2', 'a2-c2', 'Gap 3', 'have', 'am', 'was', 'did', 0, '已经买好、现在还在，用现在完成时。'),
  ROW('a2-c2-4', 'A2', 'a2-c2', 'Gap 4', 'until', 'during', 'when', 'that', 2, '“见面的时候”用 when 引导从句。'),
  ROW('a2-c2-5', 'A2', 'a2-c2', 'Gap 5', 'by', 'at', 'from', 'about', 3, 'talk about 表示谈论。'),
  ROW('a2-c3-1', 'A2', 'a2-c3', 'Gap 1', 'large', 'larger', 'largest', 'more large', 1, 'than 前面用比较级。'),
  ROW('a2-c3-2', 'A2', 'a2-c3', 'Gap 2', 'until', 'over', 'up', 'near', 2, 'up to eight 表示最多八本。'),
  ROW('a2-c3-3', 'A2', 'a2-c3', 'Gap 3', 'are', 'must', 'have', 'did', 1, '表示规定用 must + 动词原形；have 后面缺少 to。'),
  ROW('a2-c3-4', 'A2', 'a2-c3', 'Gap 4', 'must', 'can', 'have', 'should', 2, 'will have to 表示“将不得不”，will 后面不能再接情态动词。'),
  ROW('a2-c3-5', 'A2', 'a2-c3', 'Gap 5', 'without', 'unless', 'except', 'between', 2, 'every day except Sunday 表示除星期日外每天。'),
  ROW('b1-c1-1', 'B1', 'b1-c1', 'Gap 1', 'anybody', 'nobody', 'somebody', 'no one', 0, '否定句中用 anybody，避免双重否定。'),
  ROW('b1-c1-2', 'B1', 'b1-c1', 'Gap 2', 'to join', 'joining', 'join', 'joined', 1, 'suggest 后面接动词的 -ing 形式。'),
  ROW('b1-c1-3', 'B1', 'b1-c1', 'Gap 3', 'Exactly', 'Luckily', 'Suddenly', 'Similarly', 1, '原本担心，结果大家很友好，用 luckily。'),
  ROW('b1-c1-4', 'B1', 'b1-c1', 'Gap 4', 'for', 'since', 'during', 'from', 0, '现在完成时中，for 接一段时间。'),
  ROW('b1-c1-5', 'B1', 'b1-c1', 'Gap 5', 'will', 'had', 'would', 'have', 2, '过去没发生、影响到现在的假设，主句用 would。'),
  ROW('b1-c2-1', 'B1', 'b1-c2', 'Gap 1', 'agree', 'belong', 'suit', 'depend', 2, 'suit someone 表示适合某人，直接接宾语。'),
  ROW('b1-c2-2', 'B1', 'b1-c2', 'Gap 2', 'must', 'should', 'can', 'have', 3, 'no longer have to 表示不再需要。'),
  ROW('b1-c2-3', 'B1', 'b1-c2', 'Gap 3', 'with', 'from', 'of', 'by', 1, 'separate A from B 表示把两者分开。'),
  ROW('b1-c2-4', 'B1', 'b1-c2', 'Gap 4', 'to keep', 'keep', 'kept', 'keeping', 3, 'recommend 后面接 -ing，并与 taking 并列。'),
  ROW('b1-c2-5', 'B1', 'b1-c2', 'Gap 5', 'uses', 'is using', 'is used', 'used', 2, '地方是“被用来”工作的，用被动语态。'),
  ROW('b1-c3-1', 'B1', 'b1-c3', 'Gap 1', 'anybody', 'nothing', 'anything', 'nobody', 3, '表示“没有人见过它”，用 nobody 作主语。'),
  ROW('b1-c3-2', 'B1', 'b1-c3', 'Gap 2', 'hope', 'wish', 'luck', 'chance', 0, 'give up hope 表示放弃希望。'),
  ROW('b1-c3-3', 'B1', 'b1-c3', 'Gap 3', 'heard', 'listened', 'sounded', 'felt', 0, 'hear a noise 表示听到声音；listen 后面要加 to。'),
  ROW('b1-c3-4', 'B1', 'b1-c3', 'Gap 4', 'but', 'so', 'or', 'unless', 0, '又饿又脏，却没有受伤，用 but。'),
  ROW('b1-c3-5', 'B1', 'b1-c3', 'Gap 5', 'kept', 'keeps', 'is keeping', 'has kept', 3, 'since then 表示从那时到现在，用现在完成时。'),
  ROW('b2-c1-1', 'B2', 'b2-c1', 'Gap 1', 'Despite', 'Unless', 'However', 'Although', 3, '后面是完整从句，表示让步用 although；despite 后接名词。'),
  ROW('b2-c1-2', 'B2', 'b2-c1', 'Gap 2', 'suggest', 'support', 'insist', 'claim', 1, 'support a view 表示支持某种看法。'),
  ROW('b2-c1-3', 'B2', 'b2-c1', 'Gap 3', 'out', 'at', 'up', 'in', 0, 'point out 表示指出。'),
  ROW('b2-c1-4', 'B2', 'b2-c1', 'Gap 4', 'However', 'Whichever', 'Whoever', 'Whatever', 3, 'whatever the truth may be 表示“无论真相如何”。'),
  ROW('b2-c1-5', 'B2', 'b2-c1', 'Gap 5', 'unless', 'what', 'whether', 'which', 2, '问题不是“是否”该用，而是怎么用，用 whether。'),
  ROW('b2-c2-1', 'B2', 'b2-c2', 'Gap 1', 'put', 'paid', 'cut', 'given', 1, 'pay off 表示取得成功、有回报。'),
  ROW('b2-c2-2', 'B2', 'b2-c2', 'Gap 2', 'to', 'with', 'for', 'from', 2, 'make up for 表示弥补。'),
  ROW('b2-c2-3', 'B2', 'b2-c2', 'Gap 3', 'how', 'what', 'so', 'as', 0, 'how many 引导从句，表示数量之多。'),
  ROW('b2-c2-4', 'B2', 'b2-c2', 'Gap 4', 'Away', 'Long', 'Instead', 'Far', 3, 'far from being … 表示“远远不是……，反而”。'),
  ROW('b2-c2-5', 'B2', 'b2-c2', 'Gap 5', 'reliable', 'essential', 'dependent', 'necessary', 2, 'dependent on 表示依赖。'),
  ROW('b2-c3-1', 'B2', 'b2-c3', 'Gap 1', 'instead', 'opposite', 'otherwise', 'unlike', 2, 'suggest otherwise 表示“表明并非如此”。'),
  ROW('b2-c3-2', 'B2', 'b2-c3', 'Gap 2', 'more', 'fewer', 'least', 'less', 3, 'yet 表示转折：看的人多，买的可能性却更小。'),
  ROW('b2-c3-3', 'B2', 'b2-c3', 'Gap 3', 'to', 'at', 'on', 'with', 3, 'faced with 表示面对。'),
  ROW('b2-c3-4', 'B2', 'b2-c3', 'Gap 4', 'however', 'whatever', 'whenever', 'despite', 0, 'however + 形容词表示“无论多么”。'),
  ROW('b2-c3-5', 'B2', 'b2-c3', 'Gap 5', 'explain', 'cause', 'reason', 'result', 0, 'explain why 表示解释了为什么。'),
  ROW('a1-n1-1', 'A1', 'a1-n1', 'When can you have lunch here?', 'On Monday at 1 pm', 'On Tuesday at 1 pm', 'On Friday at 6 pm', NULL, 1, '星期一不营业，其他日子下午四点关门。'),
  ROW('a1-n2-1', 'A1', 'a1-n2', 'What does Kate want to know?', 'If they need eggs', 'If they need milk', 'Where the supermarket is', NULL, 0, '牛奶已经确定要买，她问的是鸡蛋。'),
  ROW('a1-n3-1', 'A1', 'a1-n3', 'Who can swim here without an adult?', 'A child of 9', 'A child of 6', 'A child of 12', NULL, 2, 'under 10 指不满十岁的孩子，十二岁不受限制。'),
  ROW('a1-n4-1', 'A1', 'a1-n4', 'What should you do to buy the bicycle?', 'Phone Ben in the morning', 'Write to Ben', 'Phone Ben in the evening', NULL, 2, 'call … after 6 pm 表示晚上六点以后打电话。'),
  ROW('a2-n1-1', 'A2', 'a2-n1', 'What does the notice tell you?', 'The stairs are being repaired.', 'The back of the building is closed.', 'You cannot take the lift.', NULL, 2, 'out of order 表示出了故障，不能使用。'),
  ROW('a2-n2-1', 'A2', 'a2-n2', 'What does Paul want Mia to do?', 'Find a different room', 'Give Josh some information', 'Come to the meeting at 2', NULL, 1, 'Could you tell Josh? 是请她把改时间的事转告 Josh。'),
  ROW('a2-n3-1', 'A2', 'a2-n3', 'What can customers do this week?', 'Buy one T-shirt and get one free', 'Buy a T-shirt at half price', 'Get three T-shirts for the price of two', NULL, 2, '买两件送第三件，就是付两件的钱拿三件。'),
  ROW('a2-n4-1', 'A2', 'a2-n4', 'What should readers do?', 'Return their books during July', 'Bring their books back before July', 'Keep their books until August', NULL, 1, 'by 30 June 表示最迟六月三十日归还。'),
  ROW('b1-n1-1', 'B1', 'b1-n1', 'Who doesn''t need to go to the check-in desk?', 'People who checked in online and have no large bags', 'People who bought their ticket online', 'Everyone who has hand luggage', NULL, 0, '要同时满足两个条件：已在网上值机，并且只带手提行李。'),
  ROW('b1-n2-1', 'B1', 'b1-n2', 'What is the company offering Ms Lee?', 'A different lamp at the same price', 'A choice between waiting and getting her money back', 'Free delivery if she waits ten days', NULL, 1, 'refund 表示退款；她可以等到货，也可以退款。'),
  ROW('b1-n3-1', 'B1', 'b1-n3', 'Why is Rob writing?', 'To ask Dan to drive instead', 'To say he cannot come on Saturday', 'To offer Dan a lift to the garage', NULL, 0, 'Would you mind taking yours? 是请 Dan 开自己的车。'),
  ROW('b1-n4-1', 'B1', 'b1-n4', 'What happens if you apply on 10 June?', 'You might not get the days you want.', 'Your request will certainly be refused.', 'You will have to take your leave in June.', NULL, 0, '过了期限仍会考虑，但要看人手够不够，所以是“可能得不到”。'),
  ROW('b2-n1-1', 'B2', 'b2-n1', 'What is the purpose of this notice?', 'To promise that the information is always correct', 'To protect the organisation if its information is wrong', 'To ask users to report mistakes on the site', NULL, 1, 'accept no responsibility 表示不承担责任，这是免责声明。'),
  ROW('b2-n2-1', 'B2', 'b2-n2', 'What does the reviewer think of the film?', 'The acting makes up for a predictable story.', 'The story is clever, but the film is too long.', 'It is worth seeing mainly for its ending.', NULL, 0, 'leads 指主演；情节老套，但演员让人不觉得时间长。'),
  ROW('b2-n3-1', 'B2', 'b2-n3', 'What is the writer''s message?', 'The plan has been accepted as it is.', 'The plan has been turned down for good.', 'The plan may be accepted if the costs are dealt with.', NULL, 2, 'once these have been addressed 表示预算问题解决后可以再审。'),
  ROW('b2-n4-1', 'B2', 'b2-n4', 'What does the writer suggest?', 'People who daydream are usually lazy.', 'The brain works best when it is kept busy.', 'We should let ourselves daydream more often.', NULL, 2, 'so rarely give it the chance 是遗憾我们很少让大脑放空。'),
  ROW('a1-d1-1', 'A1', 'a1-d1', 'How much does the man pay?', 'Five pounds', 'Three pounds', 'Two pounds', NULL, 0, '咖啡两镑加蛋糕三镑，一共五镑。'),
  ROW('a1-d2-1', 'A1', 'a1-d2', 'Where is the bank?', 'Next to the station', 'Next to the post office', 'Next to the school', NULL, 1, '女士说银行在邮局旁边；学校只是要路过。'),
  ROW('a1-d3-1', 'A1', 'a1-d3', 'What time are they going to meet?', 'At half past seven', 'At half past six', 'At seven o''clock', NULL, 2, '电影七点半开始，他们约在七点见面。'),
  ROW('a1-d4-1', 'A1', 'a1-d4', 'When are they going to play tennis?', 'On Saturday', 'On Sunday', 'On Friday', NULL, 1, '星期六她要上班，改在星期日。'),
  ROW('a1-d5-1', 'A1', 'a1-d5', 'Who is Leo?', 'The man''s brother', 'The man''s father', 'The man''s friend', NULL, 2, '男士说 that''s my friend Leo。'),
  ROW('a1-d6-1', 'A1', 'a1-d6', 'What does the woman have?', 'Coffee', 'Tea', 'Orange juice', NULL, 1, '没有橙汁，她最后要了茶。'),
  ROW('a2-d1-1', 'A2', 'a2-d1', 'How did the man travel?', 'By bus', 'By taxi', 'By train', NULL, 0, '火车停运，出租车太贵，他坐了公共汽车。'),
  ROW('a2-d2-1', 'A2', 'a2-d2', 'How many people are going to eat?', 'Four', 'Eight', 'Three', NULL, 2, '订了四位，一位朋友生病，只来三位。'),
  ROW('a2-d3-1', 'A2', 'a2-d3', 'What is the woman going to buy?', 'A scarf', 'A book', 'A mug', NULL, 2, '前两个建议都被否定，她决定买杯子 mug。'),
  ROW('a2-d4-1', 'A2', 'a2-d4', 'Why is Emma tired?', 'Her neighbours were noisy.', 'She went to a party.', 'She got up at three o''clock.', NULL, 0, '聚会是邻居开的，音乐吵到凌晨三点。'),
  ROW('a2-d5-1', 'A2', 'a2-d5', 'When will the man see the doctor?', 'On Friday', 'On Thursday', 'Tomorrow', NULL, 0, '星期四已满，最后约在星期五。'),
  ROW('a2-d6-1', 'A2', 'a2-d6', 'What didn''t the woman like?', 'The food at the hotel', 'Where the hotel was', 'Her room', NULL, 1, '她抱怨的是酒店离海滩太远，也就是位置。'),
  ROW('b1-d1-1', 'B1', 'b1-d1', 'Why isn''t the report ready?', 'He hasn''t had time to write it.', 'He needs to speak to a colleague first.', 'The meeting was moved to another day.', NULL, 1, '内容已写完，还要等 Sandra 回来核对数字。'),
  ROW('b1-d2-1', 'B1', 'b1-d2', 'Why does the man want to sell his car?', 'He rarely needs it and it costs too much.', 'He wants to buy a bigger one.', 'He has found a job in another city.', NULL, 0, '多数时间在家工作，停车又很贵（cost a fortune）。'),
  ROW('b1-d3-1', 'B1', 'b1-d3', 'What will the shop assistant do?', 'Repair the headphones', 'Return the woman''s money', 'Exchange the headphones', NULL, 2, '她选择换一副新的，即 exchange。'),
  ROW('b1-d4-1', 'B1', 'b1-d4', 'What are they going to do tonight?', 'Go to an Italian restaurant', 'Eat at home', 'Meet some friends', NULL, 1, 'stay in 表示待在家里，男士来做饭。'),
  ROW('b1-d5-1', 'B1', 'b1-d5', 'How did the man learn Spanish?', 'By studying it at university', 'By taking lessons before a trip', 'By living where it was spoken', NULL, 2, '他在智利农场工作一年，周围没人说英语。'),
  ROW('b1-d6-1', 'B1', 'b1-d6', 'What does the woman suggest?', 'Waiting until the weather is dry', 'Having the barbecue under a roof', 'Giving the food to Tim', NULL, 1, '她提议借 Tim 的车库，这样下雨也能烧烤。'),
  ROW('b2-d1-1', 'B2', 'b2-d1', 'What did the man think of the presentation?', 'It was too detailed.', 'It lacked real content.', 'It was given without energy.', NULL, 1, '他肯定热情，但嫌口号多、事实少。'),
  ROW('b2-d2-1', 'B2', 'b2-d2', 'Why did the woman refuse the job?', 'The salary was lower than she expected.', 'Her daughter could not find a school there.', 'She did not want to disrupt her child''s life.', NULL, 2, 'uproot 表示使人离开熟悉的环境；女儿刚适应学校。'),
  ROW('b2-d3-1', 'B2', 'b2-d3', 'Who is against the plan?', 'Most of the shopkeepers', 'People who live nearby', 'The council', NULL, 1, 'be all for 表示完全赞成，up in arms 表示强烈反对。'),
  ROW('b2-d4-1', 'B2', 'b2-d4', 'What made the company react?', 'A public comment', 'A series of phone calls', 'A visit to its office', NULL, 0, '电话没有用（got nowhere），公开评价后对方才联系她。'),
  ROW('b2-d5-1', 'B2', 'b2-d5', 'What is the man going to do?', 'Run the full marathon slowly', 'Give up running for good', 'Run a shorter race', NULL, 2, 'a half 指半程马拉松；play up 表示又出毛病。'),
  ROW('b2-d6-1', 'B2', 'b2-d6', 'What does the man say about the novel?', 'He stopped reading after fifty pages.', 'It took him time to get into it.', 'He enjoyed it from the very beginning.', NULL, 1, 'nearly gave up 表示差点放弃，习惯写法后就放不下了。'),
  ROW('c1-c1-1', 'C1', 'c1-c1', 'Gap 1', 'Even', 'Only', 'Ever', 'Just', 1, 'only rarely 放在句首，后面用倒装 is this the case。'),
  ROW('c1-c1-2', 'C1', 'c1-c1', 'Gap 2', 'product', 'produce', 'production', 'producer', 0, 'the product of … 表示“……的成果”。'),
  ROW('c1-c1-3', 'C1', 'c1-c1', 'Gap 3', 'so', 'very', 'much', 'too', 3, 'all too often 表示“太过经常”，带有遗憾的语气。'),
  ROW('c1-c1-4', 'C1', 'c1-c1', 'Gap 4', 'aware', 'known', 'familiar', 'knowledgeable', 0, 'be aware of 表示意识到；familiar 后面接 with。'),
  ROW('c1-c1-5', 'C1', 'c1-c1', 'Gap 5', 'by', 'on', 'for', 'under', 1, 'on the grounds that … 表示“理由是……”。'),
  ROW('c1-c2-1', 'C1', 'c1-c2', 'Gap 1', 'take', 'make', 'hold', 'give', 0, 'take issue with 表示对某观点提出异议。'),
  ROW('c1-c2-2', 'C1', 'c1-c2', 'Gap 2', 'due', 'according', 'thanks', 'owing', 1, 'according to research 表示“根据研究”。'),
  ROW('c1-c2-3', 'C1', 'c1-c2', 'Gap 3', 'deal', 'degree', 'proportion', 'scale', 2, 'a large proportion of 表示很大一部分。'),
  ROW('c1-c2-4', 'C1', 'c1-c2', 'Gap 4', 'waste', 'loss', 'useless', 'vain', 3, 'in vain 表示白费、徒劳。'),
  ROW('c1-c2-5', 'C1', 'c1-c2', 'Gap 5', 'none', 'little', 'anything', 'nothing', 3, 'next to nothing 表示几乎没有，这里指花费极少。'),
  ROW('c1-c3-1', 'C1', 'c1-c3', 'Gap 1', 'another', 'other', 'each other', 'others', 3, 'some … others … 表示“一些……另一些……”。'),
  ROW('c1-c3-2', 'C1', 'c1-c3', 'Gap 2', 'well', 'though', 'like', 'such', 1, 'as though 表示“好像”，相当于 as if。'),
  ROW('c1-c3-3', 'C1', 'c1-c3', 'Gap 3', 'matters', 'cares', 'minds', 'concerns', 0, 'what matters 表示“重要的是”。'),
  ROW('c1-c3-4', 'C1', 'c1-c3', 'Gap 4', 'sight', 'look', 'light', 'eye', 2, 'seen in this light 表示“从这个角度看”。'),
  ROW('c1-c3-5', 'C1', 'c1-c3', 'Gap 5', 'unless', 'provided', 'lest', 'despite', 1, 'provided (that) 表示“只要、前提是”。'),
  ROW('c1-n1-1', 'C1', 'c1-n1', 'What does this mean for readers?', 'Their comments may be changed or may not appear.', 'Their comments will be published exactly as written.', 'They will be told why a comment was refused.', NULL, 0, 'reserve the right to … 表示保留做某事的权利：可以删减，也可以不刊登，而且不说明理由。'),
  ROW('c1-n2-1', 'C1', 'c1-n2', 'What is the reviewer''s criticism?', 'The author played it safe.', 'The book is not funny enough.', 'The author tried too many new things.', NULL, 0, 'go through the motions 表示例行公事、没有投入；评论者希望她下次敢于冒险。'),
  ROW('c1-n3-1', 'C1', 'c1-n3', 'What is the writer doing?', 'Asking busy colleagues for a favour', 'Complaining that colleagues are too slow', 'Announcing who will do the extra work', NULL, 0, 'stretched 表示忙不过来；would not ask if … 是委婉地请人帮忙。'),
  ROW('c1-n4-1', 'C1', 'c1-n4', 'What is the writer''s view of the study?', 'Its results have been proved wrong.', 'Its results are of no interest.', 'Its results should be treated with caution.', NULL, 2, 'premature 表示为时过早，read too much into 表示过度解读。'),
  ROW('c1-d1-1', 'C1', 'c1-d1', 'How does the man feel about the pitch?', 'He doubts that it was successful.', 'He is sure they will win the contract.', 'He is annoyed that it was cancelled.', NULL, 0, '对方只是客气地说会再联系，他暗示希望不大。'),
  ROW('c1-d2-1', 'C1', 'c1-d2', 'What is the woman''s position?', 'She wants more information before deciding.', 'She is firmly opposed to the merger.', 'She supports the merger but will not say so.', NULL, 0, 'keep an open mind 表示暂不下结论；她要看到数字再决定。'),
  ROW('c1-d3-1', 'C1', 'c1-d3', 'What do we learn about Daniel?', 'He is hiding his disappointment.', 'He asked someone else to take over.', 'He has decided to leave the company.', NULL, 0, 'put a brave face on it 表示强装没事。'),
  ROW('c1-d4-1', 'C1', 'c1-d4', 'How did the man get the landlord to act?', 'By hinting that he might take things further', 'By offering to pay part of the cost', 'By refusing to pay the rent', NULL, 0, 'in passing 表示顺口一提；提到租客权利是在暗示可能采取行动。'),
  ROW('c1-d5-1', 'C1', 'c1-d5', 'What does the woman suggest?', 'Adding more examples to the talk', 'Changing the order of the sections', 'Making part of the talk shorter', NULL, 2, '她委婉地建议删掉一些例子；drag 表示拖沓。'),
  ROW('c1-d6-1', 'C1', 'c1-d6', 'Why is the woman hesitating?', 'The new role offers fewer resources.', 'She does not think she could manage a team.', 'The new role would take her away from what she enjoys.', NULL, 2, '新职位条件更好，但她就不能亲自做自己喜欢的工作了。')
) AS q(code, level, passage, prompt, option_a, option_b, option_c, option_d, answer_index, explanation)
JOIN level_passages p ON p.code = q.passage COLLATE utf8mb4_unicode_ci
ON DUPLICATE KEY UPDATE id = level_questions.id;
