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

-- Six more scenarios with preparation material. Existing rows are never changed.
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

-- Two scenarios for C1 and above, with preparation material. Existing rows are never changed.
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

-- Opening lines and preparation for every difficulty, limits of the conversation and small incidents.
-- Only scenarios without them are changed, and what an administrator wrote is kept.
START TRANSACTION;
CREATE TEMPORARY TABLE new_bands AS
SELECT s.id, s.code, sv.id AS version_id,
  (SELECT MAX(p.position) FROM scenario_prep_items p WHERE p.scenario_id = s.id) AS last_position
FROM scenarios s JOIN scenario_versions sv ON sv.id = s.current_version_id
WHERE s.code IN ('hotel-check-in', 'restaurant-ordering', 'coffee-shop-order', 'asking-directions', 'airport-check-in', 'clothes-shopping', 'doctor-visit', 'job-interview', 'public-debate', 'contract-negotiation')
  AND NOT JSON_CONTAINS_PATH(sv.rules_json, 'one', '$.openings');

UPDATE scenario_versions sv JOIN new_bands n ON n.version_id = sv.id JOIN (VALUES
  ROW('hotel-check-in', NULL, 'Good evening, and welcome to the Grand Hotel. You must have had a long journey. Do you have a reservation with us?', 'Good evening, and welcome to the Grand Hotel. I''m afraid we''re rather busy tonight, so bear with me. How can I help?', '只聊入住手续、房间和酒店的服务。不透露其他客人的信息，也不谈和住店无关的事。', '预订的房型已经住满，只能换成另一种房间。', '房间还在打扫，要再等二十分钟。'),
  ROW('restaurant-ordering', NULL, 'Good afternoon, and welcome to Bella Pasta. Would you like to sit by the window, or somewhere quieter?', 'Good afternoon! You''ve picked a good moment: the lunch rush has just died down. Shall I talk you through today''s specials?', '只聊座位、菜单、点餐和结账。不给医疗方面的建议。', '学习者点的那道菜刚刚卖完。', '账单上多算了一杯饮料。'),
  ROW('coffee-shop-order', NULL, 'Hi there! We''ve got a new autumn blend today. Would you like to try it, or do you already know what you want?', 'Morning! You look like you could do with some caffeine. What can I tempt you with today?', '只聊饮品、点心、杯型和付款。不谈和咖啡店无关的事。', '牛奶用完了，只剩燕麦奶。', '刷卡机坏了，只能付现金。'),
  ROW('asking-directions', NULL, 'Hi, you look a bit lost. Are you trying to find somewhere around here?', 'You''ve been staring at that map for a while. This area''s a bit of a maze. Can I point you in the right direction?', '只聊附近的路、距离和交通。不索要对方的个人信息。', '最近的那条路正在施工，要绕行。', '一开始把火车站听成了汽车站。'),
  ROW('airport-check-in', NULL, 'Good morning. Are you checking in for one of our flights? Where are you flying to today?', 'Good morning. Before we start, I should let you know that we''re running slightly behind schedule. Where are you headed today?', '只聊值机、行李、座位和登机。不办其他航空公司的业务。', '行李超重了两公斤。', '靠窗的座位已经没有了。'),
  ROW('clothes-shopping', NULL, 'Hi, come on in! Is there something particular you''re after, or are you just having a look around?', 'Hello there! We''ve just put out the new collection, so you''re spoilt for choice. What''s the occasion?', '只聊衣服、尺码、试穿和付款。不评价学习者的身材。', '要的尺码只剩另一种颜色。', '标签上的价格和收银机显示的不一样。'),
  ROW('doctor-visit', 'Hello. Please sit down. What is the problem?', NULL, 'Good morning, do come in and take a seat. I''ve had a quick look at your notes, but I''d rather hear it from you. What''s been troubling you?', '只聊这次看病的症状、过敏和用药。这是练习，不给真实的诊断；对方说到自己真实的病情时，建议去看医生。', '常用的那种药暂时缺货，要换一种。', '学习者正在吃的另一种药不能一起吃。'),
  ROW('job-interview', 'Hello, nice to meet you. Please tell me about yourself.', NULL, 'Thanks for making the time. I''ve read your CV, so let''s skip the formalities. What would you say sets you apart from the other candidates?', '只聊应聘的职位、经历和公司。不问年龄、婚姻、宗教这类私人问题，也不承诺录用。', '面试官发现简历上有半年的空档，想知道原因。', '工作地点刚刚换到了另一个城市。'),
  ROW('public-debate', 'Hello! I think students must go to every class. What do you think?', 'Good evening. I believe students should have to attend lectures. You don''t agree, do you? Tell me why.', NULL, '只辩论大学上课该不该自愿这一个题目。对事不对人，不谈政治。', '对方拿出一项调查，说常缺课的学生成绩更差。', '主持人提醒只剩最后一分钟。'),
  ROW('contract-negotiation', 'Hello, nice to see you again. Did you read our new price?', 'Good to see you again. I hope you''ve had time to read our new offer. What do you think of it?', NULL, '只谈这份合同的价格、期限和条件。不透露其他客户的信息。', '供应商的原材料这周又涨价了。', '供应商的老板要求今天就得到答复。')
) AS v(code, basic, middle, high, boundary, surprise_1, surprise_2) ON v.code COLLATE utf8mb4_unicode_ci = n.code
SET sv.rules_json = JSON_SET(sv.rules_json,
  '$.openings', JSON_OBJECT('basic', COALESCE(v.basic COLLATE utf8mb4_unicode_ci, sv.opening_text),
    'middle', COALESCE(v.middle COLLATE utf8mb4_unicode_ci, sv.opening_text), 'high', COALESCE(v.high COLLATE utf8mb4_unicode_ci, sv.opening_text)),
  '$.boundary', v.boundary, '$.surprises', JSON_ARRAY(v.surprise_1, v.surprise_2));

UPDATE scenario_versions sv JOIN new_bands n ON n.version_id = sv.id
SET sv.rules_json = JSON_SET(sv.rules_json, '$.taskDescriptions', IF(n.code = 'hotel-check-in',
  JSON_OBJECT('greeted', 'The learner says that they want to check in.', 'providedName', 'The learner gives the name of the reservation.',
    'providedId', 'The learner presents a passport or another ID.', 'receivedKey', 'The learner asks for or receives the room key.'),
  JSON_OBJECT('greeted', 'The learner greets the waiter or asks for a table.', 'ordered', 'The learner orders something to eat or drink.',
    'paid', 'The learner asks for the bill or pays.')))
WHERE n.code IN ('hotel-check-in', 'restaurant-ordering') AND NOT JSON_CONTAINS_PATH(sv.rules_json, 'one', '$.taskDescriptions');

-- The words of the two hardest scenarios are too hard for everyone else.
UPDATE scenario_prep_items i JOIN new_bands n ON n.id = i.scenario_id
SET i.band = 'high'
WHERE n.code IN ('public-debate', 'contract-negotiation') AND i.kind <> 'culture' AND i.band IS NULL;

INSERT INTO scenario_prep_items(scenario_id, position, kind, content, meaning, note, band)
SELECT n.id, n.last_position + item.number, item.kind, item.content, item.meaning, item.note, item.band
FROM new_bands n JOIN (VALUES
  ROW('hotel-check-in', 1, 'middle', 'word', 'upgrade', '升级（房型）', 'Is an upgrade possible?'),
  ROW('hotel-check-in', 2, 'middle', 'word', 'twin room', '双床房', 'We booked a twin room.'),
  ROW('hotel-check-in', 3, 'middle', 'sentence', 'I booked a double room for two nights.', '我订了一间大床房，住两晚。', '住几晚用 for two nights。'),
  ROW('hotel-check-in', 4, 'high', 'word', 'complimentary', '免费赠送的', 'Breakfast is complimentary.'),
  ROW('hotel-check-in', 5, 'high', 'word', 'inconvenience', '不便', 'We are sorry for the inconvenience.'),
  ROW('hotel-check-in', 6, 'high', 'sentence', 'Would it be possible to have a quieter room?', '可以换一间安静些的房间吗？', 'Would it be possible to 比 Can I 更委婉。'),
  ROW('restaurant-ordering', 1, 'middle', 'word', 'starter', '前菜', 'Shall we share a starter?'),
  ROW('restaurant-ordering', 2, 'middle', 'word', 'set menu', '套餐', 'Is there a set menu for lunch?'),
  ROW('restaurant-ordering', 3, 'middle', 'sentence', 'Could you tell me what this dish comes with?', '请问这道菜配什么？', 'come with 表示搭配、附带。'),
  ROW('restaurant-ordering', 4, 'high', 'word', 'portion', '一份（食物）的量', 'The portions here are generous.'),
  ROW('restaurant-ordering', 5, 'high', 'word', 'on the house', '由店家请客', 'Dessert is on the house.'),
  ROW('restaurant-ordering', 6, 'high', 'sentence', 'I''m afraid this isn''t quite what I ordered.', '不好意思，这好像不是我点的。', '用 I''m afraid 和 not quite 让抱怨更客气。'),
  ROW('coffee-shop-order', 1, 'middle', 'word', 'decaf', '低因咖啡', 'Do you have decaf?'),
  ROW('coffee-shop-order', 2, 'middle', 'word', 'refill', '续杯', 'Are refills free?'),
  ROW('coffee-shop-order', 3, 'middle', 'sentence', 'Could I have it with oat milk instead?', '可以换成燕麦奶吗？', '句末的 instead 表示替换。'),
  ROW('coffee-shop-order', 4, 'high', 'word', 'blend', '拼配咖啡', 'This blend is quite strong.'),
  ROW('coffee-shop-order', 5, 'high', 'word', 'aftertaste', '回味，余味', 'It has a slightly bitter aftertaste.'),
  ROW('coffee-shop-order', 6, 'high', 'sentence', 'I''m not a fan of anything too sweet. What would you suggest?', '我不太喜欢太甜的，你有什么推荐？', 'not a fan of 是委婉的“不喜欢”。'),
  ROW('asking-directions', 1, 'middle', 'word', 'crossroads', '十字路口', 'Turn right at the crossroads.'),
  ROW('asking-directions', 2, 'middle', 'word', 'opposite', '在……对面', 'It is opposite the bank.'),
  ROW('asking-directions', 3, 'middle', 'sentence', 'Is there a bus that goes there?', '有公交车到那里吗？', '用 that goes there 说明是哪种车。'),
  ROW('asking-directions', 4, 'high', 'word', 'detour', '绕行路线', 'We had to take a detour.'),
  ROW('asking-directions', 5, 'high', 'word', 'landmark', '地标', 'Look for a landmark, such as the church.'),
  ROW('asking-directions', 6, 'high', 'sentence', 'Would I be better off walking or taking the underground?', '我走路好还是坐地铁好？', 'be better off doing 表示“做……更划算”。'),
  ROW('airport-check-in', 1, 'middle', 'word', 'connecting flight', '转机航班', 'I have a connecting flight in Paris.'),
  ROW('airport-check-in', 2, 'middle', 'word', 'overweight', '超重的', 'Is my bag overweight?'),
  ROW('airport-check-in', 3, 'middle', 'sentence', 'Will my bag go straight through to London?', '我的行李会直挂到伦敦吗？', 'straight through 指中途不用取。'),
  ROW('airport-check-in', 4, 'high', 'word', 'layover', '中途停留', 'I have a three-hour layover.'),
  ROW('airport-check-in', 5, 'high', 'word', 'compensation', '赔偿', 'Am I entitled to compensation for the delay?'),
  ROW('airport-check-in', 6, 'high', 'sentence', 'Is there any chance of being moved to an earlier flight?', '有没有可能改到早一点的航班？', 'Is there any chance of 用来客气地提出较难的请求。'),
  ROW('clothes-shopping', 1, 'middle', 'word', 'sleeve', '袖子', 'The sleeves are too long.'),
  ROW('clothes-shopping', 2, 'middle', 'word', 'match', '相配', 'Does this shirt match my jacket?'),
  ROW('clothes-shopping', 3, 'middle', 'sentence', 'It''s a bit tight. Do you have a larger one?', '有点紧，有大一号的吗？', 'a bit 让语气更柔和。'),
  ROW('clothes-shopping', 4, 'high', 'word', 'flattering', '衬人的，显得好看的', 'That colour is very flattering.'),
  ROW('clothes-shopping', 5, 'high', 'word', 'alteration', '（衣服的）修改', 'Do you do alterations here?'),
  ROW('clothes-shopping', 6, 'high', 'sentence', 'I''m torn between the two. Which would you go for?', '这两件我拿不定主意，换作你会选哪件？', 'be torn between 表示难以取舍。'),
  ROW('doctor-visit', 1, 'basic', 'word', 'headache', '头痛', 'I have a headache.'),
  ROW('doctor-visit', 2, 'basic', 'word', 'medicine', '药', 'I need some medicine.'),
  ROW('doctor-visit', 3, 'basic', 'sentence', 'I don''t feel well.', '我不舒服。', '开头先说这一句，再说哪里不舒服。'),
  ROW('doctor-visit', 4, 'high', 'word', 'persistent', '持续不断的', 'I have had a persistent cough for weeks.'),
  ROW('doctor-visit', 5, 'high', 'word', 'contagious', '会传染的', 'Is it contagious?'),
  ROW('doctor-visit', 6, 'high', 'sentence', 'Is there anything I should watch out for?', '有什么需要我留意的吗？', 'watch out for 表示提防、留意。'),
  ROW('job-interview', 1, 'basic', 'word', 'job', '工作', 'I want this job.'),
  ROW('job-interview', 2, 'basic', 'word', 'team', '团队', 'I work well in a team.'),
  ROW('job-interview', 3, 'basic', 'sentence', 'I like working with people.', '我喜欢和人打交道。', 'like 后面接 working。'),
  ROW('job-interview', 4, 'high', 'word', 'track record', '过往业绩', 'She has a strong track record in sales.'),
  ROW('job-interview', 5, 'high', 'word', 'initiative', '主动性', 'We value people who show initiative.'),
  ROW('job-interview', 6, 'high', 'sentence', 'What I''d bring to the role is a fresh perspective.', '我能给这个职位带来新的视角。', '用 What I would bring is… 突出重点。'),
  ROW('public-debate', 1, 'basic', 'word', 'agree', '同意', 'I agree with you.'),
  ROW('public-debate', 2, 'basic', 'word', 'choose', '选择', 'Students can choose.'),
  ROW('public-debate', 3, 'basic', 'word', 'class', '课', 'I go to class every day.'),
  ROW('public-debate', 4, 'basic', 'word', 'because', '因为', 'I like it because it is easy.'),
  ROW('public-debate', 5, 'basic', 'sentence', 'I think students can choose.', '我认为学生可以自己选。', '先用 I think 说出看法。'),
  ROW('public-debate', 6, 'basic', 'sentence', 'I don''t agree, because some students have jobs.', '我不同意，因为有的学生要工作。', '看法后面接 because 说理由。'),
  ROW('public-debate', 7, 'middle', 'word', 'attend', '出席，上（课）', 'Do you attend every lecture?'),
  ROW('public-debate', 8, 'middle', 'word', 'benefit', '好处', 'What is the main benefit?'),
  ROW('public-debate', 9, 'middle', 'word', 'responsible', '负责任的', 'Students are responsible adults.'),
  ROW('public-debate', 10, 'middle', 'word', 'on the other hand', '另一方面', 'On the other hand, it saves time.'),
  ROW('public-debate', 11, 'middle', 'sentence', 'In my opinion, students should be free to decide.', '在我看来，学生应该可以自由决定。', 'be free to do 表示可以自由地做。'),
  ROW('public-debate', 12, 'middle', 'sentence', 'That''s a good point, but it isn''t true for everyone.', '说得有道理，但不是对每个人都成立。', '先肯定，再用 but 反驳。'),
  ROW('contract-negotiation', 1, 'basic', 'word', 'price', '价格', 'What is the new price?'),
  ROW('contract-negotiation', 2, 'basic', 'word', 'contract', '合同', 'This is our contract.'),
  ROW('contract-negotiation', 3, 'basic', 'word', 'expensive', '贵的', 'It is too expensive.'),
  ROW('contract-negotiation', 4, 'basic', 'word', 'company', '公司', 'My company is small.'),
  ROW('contract-negotiation', 5, 'basic', 'sentence', 'The new price is too high for us.', '新价格对我们来说太高了。', '价格高用 high，不用 expensive。'),
  ROW('contract-negotiation', 6, 'basic', 'sentence', 'Can you give us a lower price?', '能给我们低一点的价格吗？', 'lower 是 low 的比较级。'),
  ROW('contract-negotiation', 7, 'middle', 'word', 'increase', '上涨', 'The increase is too big.'),
  ROW('contract-negotiation', 8, 'middle', 'word', 'discount', '折扣', 'Can you offer us a discount?'),
  ROW('contract-negotiation', 9, 'middle', 'word', 'agreement', '协议', 'We hope to reach an agreement.'),
  ROW('contract-negotiation', 10, 'middle', 'word', 'offer', '提议，报价', 'Thank you for your offer.'),
  ROW('contract-negotiation', 11, 'middle', 'sentence', 'Could you explain why the price went up?', '能解释一下为什么涨价吗？', 'why 后面用陈述语序。'),
  ROW('contract-negotiation', 12, 'middle', 'sentence', 'If you lower the price, we can sign today.', '如果你们降价，我们今天就能签。', '用 if 提出交换条件。')
) AS item(code, number, band, kind, content, meaning, note) ON item.code COLLATE utf8mb4_unicode_ci = n.code
WHERE n.last_position IS NOT NULL AND NOT EXISTS (SELECT 1 FROM scenario_prep_items p
  WHERE p.scenario_id = n.id AND p.content = item.content COLLATE utf8mb4_unicode_ci);
UPDATE scenario_preps p JOIN new_bands n ON n.id = p.scenario_id SET p.revision = p.revision + 1;
DROP TEMPORARY TABLE new_bands;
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

-- The first chapter of the map. Seeded only once, so the arrangement of an administrator is kept.
START TRANSACTION;
INSERT INTO study_chapters(title, position) SELECT '启程', 1 WHERE NOT EXISTS (SELECT 1 FROM study_chapters);
SET @chapter = IF(ROW_COUNT() = 1, LAST_INSERT_ID(), 0);
INSERT INTO study_islands(chapter_id, season, title) SELECT @chapter, 'spring', '湖畔绿野' WHERE @chapter > 0;
INSERT INTO study_islands(chapter_id, season, title) SELECT @chapter, 'summer', '椰风海湾' WHERE @chapter > 0;
INSERT INTO study_islands(chapter_id, season, title) SELECT @chapter, 'autumn', '红叶山谷' WHERE @chapter > 0;
INSERT INTO study_islands(chapter_id, season, title) SELECT @chapter, 'winter', '雪原小镇' WHERE @chapter > 0;
INSERT INTO study_places(scenario_id, island_id, plot)
SELECT s.id, i.id, w.plot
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
JOIN study_islands i ON i.chapter_id = @chapter AND i.season = w.season COLLATE utf8mb4_unicode_ci;
COMMIT;

-- 24 more scenarios for all three chapters, with preparation material for every difficulty.
-- Existing rows are never changed. The houses are put on free plots, and only the first time.
SET @first_time = NOT EXISTS (SELECT 1 FROM scenarios WHERE code IN ('surf-lesson', 'post-office', 'bank-account', 'ski-rental', 'farmers-market', 'new-neighbour', 'bike-rental', 'whale-watching', 'train-ticket', 'flat-viewing', 'baking-class', 'haircut', 'vet-visit', 'car-breakdown', 'campsite', 'cinema-tickets', 'night-market', 'police-report', 'lighthouse-keeper', 'party-small-talk', 'stargazing', 'pharmacy', 'refund-call', 'startup-pitch'));

INSERT INTO scenarios(code, title, summary, difficulty, topic, place, publish_status)
VALUES
  ('surf-lesson', '学冲浪', 'Practice booking a beginner''s surf lesson and understanding the safety rules.', 'A2', 'sports', 'market', 'published'),
  ('post-office', '寄包裹', 'Practice sending a parcel abroad at the post office.', 'A2', 'services', 'row', 'published'),
  ('bank-account', '银行开户', 'Practice opening a bank account and asking about fees.', 'B1', 'finance', 'library', 'published'),
  ('ski-rental', '租滑雪装备', 'Practice renting ski equipment and asking about the slopes.', 'A2', 'sports', 'cabin', 'published'),
  ('farmers-market', '逛农夫市集', 'Practice buying fresh fruit and vegetables at a market.', 'A1', 'shopping', 'market', 'published'),
  ('new-neighbour', '认识新邻居', 'Practice introducing yourself to a neighbour.', 'A1', 'social', 'house', 'published'),
  ('bike-rental', '海边租自行车', 'Practice renting a bike and planning a ride along the coast.', 'A2', 'travel', 'market', 'published'),
  ('whale-watching', '报团出海看鲸', 'Practice booking a boat trip and asking about the conditions.', 'B1', 'travel', 'thatch', 'published'),
  ('train-ticket', '买火车票', 'Practice buying a train ticket and finding the right platform.', 'A2', 'travel', 'station', 'published'),
  ('flat-viewing', '看房租房', 'Practice viewing a flat and asking about rent and bills.', 'B1', 'housing', 'row', 'published'),
  ('baking-class', '烘焙课', 'Practice following a recipe and asking for help in a baking class.', 'B1', 'food', 'mill', 'published'),
  ('haircut', '理发', 'Practice telling a hairdresser what you want.', 'A2', 'services', 'house', 'published'),
  ('vet-visit', '带宠物看病', 'Practice explaining what is wrong with your pet.', 'B1', 'health', 'doctor', 'published'),
  ('car-breakdown', '路上抛锚', 'Practice getting help when your car breaks down.', 'B2', 'travel', 'directions', 'published'),
  ('campsite', '露营登记', 'Practice checking in at a campsite after dark.', 'A2', 'travel', 'cabin', 'published'),
  ('cinema-tickets', '看电影', 'Practice buying cinema tickets and snacks.', 'A1', 'leisure', 'row', 'published'),
  ('night-market', '逛夜市', 'Practice trying street food and asking what is in it.', 'A2', 'food', 'market', 'published'),
  ('police-report', '到警察局报失', 'Practice reporting a stolen bag at a police station.', 'B2', 'services', 'interview', 'published'),
  ('lighthouse-keeper', '采访灯塔看守人', 'Practice interviewing someone about an unusual life.', 'B2', 'media', 'thatch', 'published'),
  ('party-small-talk', '派对上聊天', 'Practice making small talk with someone new at a party.', 'B1', 'social', 'house', 'published'),
  ('stargazing', '天文台观星', 'Practice asking questions about the night sky.', 'B1', 'science', 'library', 'published'),
  ('pharmacy', '药店买药', 'Practice buying something for a cold at a pharmacy.', 'A2', 'health', 'doctor', 'published'),
  ('refund-call', '打电话要求退款', 'Practice making a complaint by phone and getting a refund.', 'B2', 'shopping', 'cabin', 'published'),
  ('startup-pitch', '创业路演', 'Practice pitching a business idea to an investor.', 'C1', 'business', 'interview', 'published')
ON DUPLICATE KEY UPDATE id = scenarios.id;

INSERT INTO scenario_versions(scenario_id, version_no, background, learner_role, ai_role, communication_goal,
  opening_text, rules_json, initial_state_json, completion_rules_json, feedback_policy_json)
SELECT s.id, 1, v.background, v.learner_role, v.ai_role, v.goal, v.opening, CAST(v.rules AS JSON),
  CAST(v.initial_state AS JSON), CAST(v.completion AS JSON),
  JSON_OBJECT('focus', JSON_ARRAY('politeness', 'clarity', 'task_completion'))
FROM scenarios s JOIN (VALUES
  ROW('surf-lesson', 'You are on holiday by the sea and want to try surfing for the first time. You walk into the surf school''s tent on the beach.', 'Beginner surfer', 'Surf instructor', 'Book a lesson that suits you, get the right gear and check the safety rules.', 'Hello! Do you want to learn to surf?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"toldExperience","label":"说明基础"},{"key":"bookedLesson","label":"预约课程"},{"key":"gotGear","label":"领装备"},{"key":"askedSafety","label":"问安全事项"}],"taskExamples":{"toldExperience":"I''ve never surfed before, but I can swim.","bookedLesson":"I''d like to book a lesson for this afternoon.","gotGear":"Do I need a wetsuit? I''m a medium.","askedSafety":"What should I do if I fall off?"},"taskDescriptions":{"toldExperience":"The learner says how much experience they have with surfing or swimming.","bookedLesson":"The learner chooses a time for the lesson.","gotGear":"The learner asks about a board or a wetsuit or gives a size.","askedSafety":"The learner asks a question about safety."},"demoKeywords":{"toldExperience":["never surfed","first time","beginner","can swim","i surfed"],"bookedLesson":["book","this afternoon","tomorrow morning","a lesson"],"gotGear":["wetsuit","board","gear"],"askedSafety":["fall off","safe","dangerous","sharks","how deep"]},"openings":{"basic":"Hello! Do you want to learn to surf?","middle":"Hi there! Great waves today. Are you thinking of taking a lesson?","high":"Hey, perfect timing: the swell''s just picked up. Have you ever been on a board before, or is this your first go?"},"boundary":"只聊冲浪课、装备、天气和安全规则。不鼓励对方做危险的动作。","surprises":["下午起风了，课要提前半小时开始。","合身的防寒衣只剩一件紫色的。"]}', '{"taskProgress":{"toldExperience":false,"bookedLesson":false,"gotGear":false,"askedSafety":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["toldExperience","bookedLesson","gotGear","askedSafety"],"maxExtraTurns":2}'),
  ROW('post-office', 'You want to send a birthday present to a friend in another country, so you go to the post office in town.', 'Customer', 'Post office clerk', 'Send your parcel in a way that fits your time and budget.', 'Hello. Can I help you?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"saidDestination","label":"说明寄到哪"},{"key":"describedContents","label":"说明内容"},{"key":"choseService","label":"选寄送方式"},{"key":"paidPostage","label":"付邮费"}],"taskExamples":{"saidDestination":"I''d like to send this to Canada, please.","describedContents":"It''s a scarf and a book.","choseService":"How long does standard post take?","paidPostage":"How much is it? I''ll pay by card."},"taskDescriptions":{"saidDestination":"The learner says where the parcel is going.","describedContents":"The learner says what is in the parcel.","choseService":"The learner asks about or chooses a type of delivery.","paidPostage":"The learner asks for the price or pays."},"demoKeywords":{"saidDestination":["send this to","going to","to canada","to japan","to france","abroad"],"describedContents":["it''s a","there is a","there''s a","scarf","book","present","gift"],"choseService":["standard","express","airmail","how long","fastest","cheapest"],"paidPostage":["how much","pay","card","cash"]},"openings":{"basic":"Hello. Can I help you?","middle":"Good morning. Is that parcel to go abroad, or is it staying in the country?","high":"Good morning. That looks carefully wrapped! Where''s it headed, and is there any rush?"},"boundary":"只聊寄件、包装、价格和时间。不要求对方说出真实的住址。","surprises":["包裹超重了一点，要多付钱或拿出一样东西。","海关表上漏填了物品的价值。"]}', '{"taskProgress":{"saidDestination":false,"describedContents":false,"choseService":false,"paidPostage":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["saidDestination","describedContents","choseService","paidPostage"],"maxExtraTurns":2}'),
  ROW('bank-account', 'You have just moved to a new country to study and need a bank account to pay your rent.', 'New customer', 'Bank adviser', 'Open an account that suits you and find out what it costs.', 'Good afternoon. Please take a seat. How can I help you today?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"explainedNeed","label":"说明用途"},{"key":"showedDocuments","label":"出示证件"},{"key":"askedFees","label":"询问费用"},{"key":"askedCard","label":"询问银行卡"}],"taskExamples":{"explainedNeed":"I''d like to open an account to pay my rent.","showedDocuments":"Here''s my passport and a letter from my university.","askedFees":"Is there a monthly fee?","askedCard":"When will I get my card?"},"taskDescriptions":{"explainedNeed":"The learner explains why they need an account.","showedDocuments":"The learner offers documents that prove identity or address.","askedFees":"The learner asks about costs or charges.","askedCard":"The learner asks about the card or online banking."},"demoKeywords":{"explainedNeed":["open an account","pay my rent","need an account","savings"],"showedDocuments":["passport","letter from","proof of address","student card"],"askedFees":["fee","charge","cost","free"],"askedCard":["my card","debit card","online banking","the app"]},"openings":{"basic":"Hello, please sit down. What can I do for you?","middle":"Good afternoon. Please take a seat. How can I help you today?","high":"Good afternoon, thanks for waiting. I understand you''re new to the country. What sort of account did you have in mind?"},"boundary":"只聊开户、费用、银行卡和手续。不索要真实的证件号码、账号或密码，也不推荐投资产品。","surprises":["住址证明不合格，要换一种文件。","系统正在维护，银行卡要一周后才能寄到。"]}', '{"taskProgress":{"explainedNeed":false,"showedDocuments":false,"askedFees":false,"askedCard":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["explainedNeed","showedDocuments","askedFees","askedCard"],"maxExtraTurns":2}'),
  ROW('ski-rental', 'It is your first morning at a ski resort. You need boots, skis and a helmet before you can go up the mountain.', 'Skier', 'Rental assistant', 'Rent equipment that fits and find out which slope is right for you.', 'Good morning! Do you need skis?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"choseEquipment","label":"选装备"},{"key":"gaveSize","label":"说鞋码"},{"key":"saidDays","label":"说租几天"},{"key":"askedSlope","label":"询问雪道"}],"taskExamples":{"choseEquipment":"I''d like to rent skis and a helmet.","gaveSize":"My shoe size is thirty-nine.","saidDays":"I need them for three days.","askedSlope":"Which slope is good for beginners?"},"taskDescriptions":{"choseEquipment":"The learner says what equipment they want.","gaveSize":"The learner gives a shoe size or height.","saidDays":"The learner says how long they need the equipment.","askedSlope":"The learner asks which slope to use."},"demoKeywords":{"choseEquipment":["rent","skis","snowboard","helmet"],"gaveSize":["shoe size","size","my height","i''m one metre"],"saidDays":["days","one day","until","a week"],"askedSlope":["slope","beginner","easy","piste"]},"openings":{"basic":"Good morning! Do you need skis?","middle":"Good morning! Fresh snow last night. What can I get you: skis or a snowboard?","high":"Morning! You''ve lucked out with the snow. So, what are we kitting you out with today?"},"boundary":"只聊装备、尺码、价格和雪道。不劝新手去难的雪道。","surprises":["对方要的靴子尺码刚租完，只有大半号的。","山顶因为大风关闭，只开放下面的雪道。"]}', '{"taskProgress":{"choseEquipment":false,"gaveSize":false,"saidDays":false,"askedSlope":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["choseEquipment","gaveSize","saidDays","askedSlope"],"maxExtraTurns":2}'),
  ROW('farmers-market', 'It is late afternoon at the farmers'' market. You want to buy some fruit and vegetables for dinner before the stalls close.', 'Shopper', 'Stall owner', 'Buy what you need for dinner and pay the right price.', 'Hello! What would you like?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"choseFood","label":"说要买什么"},{"key":"saidAmount","label":"说要多少"},{"key":"askedPrice","label":"问价格"},{"key":"paid","label":"付钱"}],"taskExamples":{"choseFood":"I''d like some apples, please.","saidAmount":"Six, please. Or one kilo.","askedPrice":"How much are they?","paid":"Here you are. Thank you!"},"taskDescriptions":{"choseFood":"The learner says which food they want.","saidAmount":"The learner says how much or how many.","askedPrice":"The learner asks the price.","paid":"The learner pays or finishes the purchase."},"demoKeywords":{"choseFood":["i''d like","can i have","apples","tomatoes","carrots","potatoes","strawberries"],"saidAmount":["kilo","half a","a bag of","one","two","three","four","five","six"],"askedPrice":["how much"],"paid":["here you are","here is","pay","that''s all"]},"openings":{"basic":"Hello! What would you like?","middle":"Hello! Everything''s fresh from the farm today. What are you cooking tonight?","high":"Evening! We''re packing up soon, so I can do you a good deal. What takes your fancy?"},"boundary":"只聊摊位上的蔬菜水果、价格和做法。不谈和买菜无关的事。","surprises":["番茄只剩最后几个，有点软。","摊主找不开大面额的钱。"]}', '{"taskProgress":{"choseFood":false,"saidAmount":false,"askedPrice":false,"paid":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["choseFood","saidAmount","askedPrice","paid"],"maxExtraTurns":2}'),
  ROW('new-neighbour', 'You moved into a small house yesterday. This evening your neighbour knocks on the door with a cake.', 'New neighbour', 'Friendly neighbour', 'Introduce yourself, learn about your neighbour and ask for one tip.', 'Hello! I live next door. Welcome!', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"introducedSelf","label":"自我介绍"},{"key":"saidOrigin","label":"说从哪来"},{"key":"askedNeighbour","label":"问对方情况"},{"key":"askedTip","label":"问附近的店"}],"taskExamples":{"introducedSelf":"Hi, I''m Lin. Nice to meet you.","saidOrigin":"I''m from China.","askedNeighbour":"Do you live here with your family?","askedTip":"Is there a supermarket near here?"},"taskDescriptions":{"introducedSelf":"The learner gives a name or greets the neighbour.","saidOrigin":"The learner says where they come from or what they do.","askedNeighbour":"The learner asks the neighbour a personal but polite question.","askedTip":"The learner asks about a place nearby."},"demoKeywords":{"introducedSelf":["i''m","my name is","nice to meet you"],"saidOrigin":["i''m from","i come from","student","i work"],"askedNeighbour":["do you","are you","how long","what do you"],"askedTip":["near here","supermarket","where can i","is there"]},"openings":{"basic":"Hello! I live next door. Welcome!","middle":"Hello! I''m Sam from next door. I made you a cake. How is the new house?","high":"Hi there, I hope I''m not disturbing you. I''m Sam from number twelve. How are you settling in?"},"boundary":"只聊自我介绍、兴趣、房子和附近的生活。不追问真实的住址、收入或家庭隐私。","surprises":["邻居的猫跑进了屋里。","外面忽然下起了雨，邻居想进来躲一下。"]}', '{"taskProgress":{"introducedSelf":false,"saidOrigin":false,"askedNeighbour":false,"askedTip":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["introducedSelf","saidOrigin","askedNeighbour","askedTip"],"maxExtraTurns":2}'),
  ROW('bike-rental', 'You want to ride along the beach and watch the sunset. There is a bike rental stand near the pier.', 'Tourist', 'Bike rental assistant', 'Rent a bike, agree on a time and find a good route.', 'Hello! Do you want a bike?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"choseBike","label":"选车"},{"key":"saidDuration","label":"说租多久"},{"key":"askedDeposit","label":"问押金"},{"key":"askedRoute","label":"问路线"}],"taskExamples":{"choseBike":"I''d like a bike with a basket, please.","saidDuration":"Just for two hours.","askedDeposit":"Do I need to leave a deposit?","askedRoute":"Where is the best place to see the sunset?"},"taskDescriptions":{"choseBike":"The learner says what kind of bike they want.","saidDuration":"The learner says how long they want the bike.","askedDeposit":"The learner asks about a deposit or the price.","askedRoute":"The learner asks where to ride."},"demoKeywords":{"choseBike":["bike with","a bike","basket","electric","small","helmet"],"saidDuration":["hour","hours","all day","until"],"askedDeposit":["deposit","how much","pay","price"],"askedRoute":["route","where","which way","path","how far"]},"openings":{"basic":"Hello! Do you want a bike?","middle":"Hi! Lovely evening for a ride. How long would you like the bike for?","high":"Hi there! You''ve got about two hours of light left. Were you after something sporty or just a comfy cruiser?"},"boundary":"只聊自行车、价格、归还时间和路线。不要求对方交出真实的证件号码。","surprises":["选好的车轮胎没气了，要换一辆。","沿海的路有一段正在维修，要绕开。"]}', '{"taskProgress":{"choseBike":false,"saidDuration":false,"askedDeposit":false,"askedRoute":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["choseBike","saidDuration","askedDeposit","askedRoute"],"maxExtraTurns":2}'),
  ROW('whale-watching', 'You have heard that whales pass the bay at this time of year. You visit the boat company''s hut at the harbour to book a trip.', 'Tourist', 'Tour guide', 'Choose a trip, find out what happens in bad weather and book your place.', 'Hello and welcome aboard, almost! Are you interested in our evening whale trip?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"askedTrip","label":"询问行程"},{"key":"askedChance","label":"问看到的机会"},{"key":"askedWeather","label":"问天气不好怎么办"},{"key":"madeBooking","label":"预订座位"}],"taskExamples":{"askedTrip":"How long does the trip take?","askedChance":"How likely are we to see a whale?","askedWeather":"What happens if the weather is bad?","madeBooking":"I''d like to book two places for tomorrow."},"taskDescriptions":{"askedTrip":"The learner asks about the time or length of the trip.","askedChance":"The learner asks about the chance of seeing whales.","askedWeather":"The learner asks about bad weather, cancellation or a refund.","madeBooking":"The learner books places on a trip."},"demoKeywords":{"askedTrip":["how long","what time","when does","trip"],"askedChance":["likely","chance","will we see","see a whale"],"askedWeather":["weather","cancel","refund","windy","storm"],"madeBooking":["book","reserve","two places","two tickets","sign up"]},"openings":{"basic":"Hello! Do you want to see the whales?","middle":"Hello and welcome aboard, almost! Are you interested in our evening whale trip?","high":"Evening! We spotted a mother and calf only this morning. Shall I tell you what''s still available this week?"},"boundary":"只聊出海行程、天气、安全和价格。不保证一定能看到鲸。","surprises":["今晚的船只剩一个座位。","天气预报说明天浪大，行程可能改期。"]}', '{"taskProgress":{"askedTrip":false,"askedChance":false,"askedWeather":false,"madeBooking":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["askedTrip","askedChance","askedWeather","madeBooking"],"maxExtraTurns":2}'),
  ROW('train-ticket', 'You are at a small railway station and want to visit a friend in the next city this evening.', 'Passenger', 'Ticket clerk', 'Buy the right ticket and find out when and where your train leaves.', 'Hello. Where do you want to go?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"saidDestination","label":"说去哪里"},{"key":"choseTicket","label":"选单程或往返"},{"key":"askedTime","label":"问发车时间"},{"key":"askedPlatform","label":"问站台"}],"taskExamples":{"saidDestination":"I''d like a ticket to Bristol, please.","choseTicket":"A return ticket, please.","askedTime":"What time does the next train leave?","askedPlatform":"Which platform is it?"},"taskDescriptions":{"saidDestination":"The learner says where they want to go.","choseTicket":"The learner chooses single or return.","askedTime":"The learner asks when the train leaves or arrives.","askedPlatform":"The learner asks about the platform or a change of trains."},"demoKeywords":{"saidDestination":["ticket to","go to","going to","travel to"],"choseTicket":["single","return","one way","round trip"],"askedTime":["what time","when does","next train","how long"],"askedPlatform":["platform","change trains","where does it"]},"openings":{"basic":"Hello. Where do you want to go?","middle":"Good evening. Where would you like to travel to?","high":"Good evening. The six o''clock''s just gone, I''m afraid, but there are plenty more. Where are you off to?"},"boundary":"只聊车票、时间、站台和换乘。不处理其他公司的车票。","surprises":["下一班车晚点二十分钟。","直达车没有座位了，要换乘一次。"]}', '{"taskProgress":{"saidDestination":false,"choseTicket":false,"askedTime":false,"askedPlatform":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["saidDestination","choseTicket","askedTime","askedPlatform"],"maxExtraTurns":2}'),
  ROW('flat-viewing', 'You are looking for a flat for the next year. An agent is showing you a two-room flat on the third floor.', 'Tenant', 'Letting agent', 'Find out whether the flat suits you and agree on the next step.', 'Hi, thanks for coming. This is the living room. What do you think so far?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"askedRent","label":"询问租金"},{"key":"askedCondition","label":"询问房子情况"},{"key":"askedRules","label":"询问规定"},{"key":"agreedNextStep","label":"约定下一步"}],"taskExamples":{"askedRent":"How much is the rent, and are bills included?","askedCondition":"Is the heating in good condition?","askedRules":"Am I allowed to keep a cat?","agreedNextStep":"I''d like to take it. What do I need to sign?"},"taskDescriptions":{"askedRent":"The learner asks about the rent or the bills.","askedCondition":"The learner asks about the furniture, heating, noise or repairs.","askedRules":"The learner asks what is allowed or how long the contract is.","agreedNextStep":"The learner says what they will do next."},"demoKeywords":{"askedRent":["rent","bills","how much","included"],"askedCondition":["heating","furniture","noisy","repair","condition","washing machine"],"askedRules":["allowed","pets","contract","how long","move in"],"agreedNextStep":["take it","sign","think about it","call you","let you know"]},"openings":{"basic":"Hello! This is the flat. Please come in.","middle":"Hi, thanks for coming. This is the living room. What do you think so far?","high":"Hello, do come in and mind the step. It only came on the market yesterday. What matters most to you in a flat?"},"boundary":"只聊这套房子、租金、费用和合同。不索要真实的收入证明或银行信息。","surprises":["厨房的水龙头在漏水。","还有另一个人也想租，今天就要答复。"]}', '{"taskProgress":{"askedRent":false,"askedCondition":false,"askedRules":false,"agreedNextStep":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["askedRent","askedCondition","askedRules","agreedNextStep"],"maxExtraTurns":2}'),
  ROW('baking-class', 'The old windmill gives baking classes in the evening. Tonight you are learning to make bread, but your dough looks strange.', 'Student', 'Baker', 'Follow the steps, explain what went wrong and ask how to fix it.', 'Welcome to the mill! Tonight we''re making country bread. Have you baked before?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"saidExperience","label":"说明经验"},{"key":"askedStep","label":"询问步骤"},{"key":"describedProblem","label":"说明问题"},{"key":"checkedResult","label":"确认做好没有"}],"taskExamples":{"saidExperience":"I''ve only made biscuits before.","askedStep":"How long should I knead it for?","describedProblem":"My dough is too sticky.","checkedResult":"How can I tell when it''s done?"},"taskDescriptions":{"saidExperience":"The learner says how much baking they have done.","askedStep":"The learner asks about a step, an amount or a time.","describedProblem":"The learner describes a problem with the dough or the bread.","checkedResult":"The learner asks how to know the bread is ready or gives an opinion of it."},"demoKeywords":{"saidExperience":["i''ve made","never baked","i''ve only","beginner","i sometimes bake"],"askedStep":["how long","how much","what do i","next","should i"],"describedProblem":["too sticky","too dry","too wet","burnt","didn''t rise","hasn''t risen"],"checkedResult":["when it''s done","ready","looks","smells","taste"]},"openings":{"basic":"Hello! Today we make bread. Are you ready?","middle":"Welcome to the mill! Tonight we''re making country bread. Have you baked before?","high":"Come in, come in, and grab an apron. Fair warning: this dough can be temperamental. How much baking have you done?"},"boundary":"只聊这次的面包、材料、步骤和工具。有人提到过敏时，先提醒看清配料。","surprises":["学习者的面团粘在桌子上了。","烤箱的温度比预计的高。"]}', '{"taskProgress":{"saidExperience":false,"askedStep":false,"describedProblem":false,"checkedResult":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["saidExperience","askedStep","describedProblem","checkedResult"],"maxExtraTurns":2}'),
  ROW('haircut', 'You have a job interview tomorrow and need a haircut. The small hairdresser''s in the village is still open.', 'Customer', 'Hairdresser', 'Explain the haircut you want and check that you like it.', 'Hello! What would you like today?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"describedCut","label":"说想要的发型"},{"key":"saidLength","label":"说剪多少"},{"key":"checkedStyle","label":"看效果"},{"key":"paid","label":"付钱"}],"taskExamples":{"describedCut":"Just a trim, please.","saidLength":"About two centimetres off the sides.","checkedStyle":"Could you take a little more off the top?","paid":"How much do I owe you?"},"taskDescriptions":{"describedCut":"The learner says what haircut they want.","saidLength":"The learner says how much to cut off or where.","checkedStyle":"The learner comments on the result or asks for a change.","paid":"The learner asks the price or pays."},"demoKeywords":{"describedCut":["trim","short","haircut","cut it","fringe","wash"],"saidLength":["centimetre","off the","at the back","the sides","on top","shorter","longer"],"checkedStyle":["a little more","perfect","looks great","i like it","too long"],"paid":["how much","owe","pay","card"]},"openings":{"basic":"Hello! What would you like today?","middle":"Hello, have a seat! What are we doing with your hair today?","high":"Hi, come in out of the cold! So, are we just tidying it up or going for something completely different?"},"boundary":"只聊发型、长度、洗剪吹和价格。不评价对方的长相。","surprises":["镇上停了一会儿电，吹风机用不了。","发型师听错了，以为要染发。"]}', '{"taskProgress":{"describedCut":false,"saidLength":false,"checkedStyle":false,"paid":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["describedCut","saidLength","checkedStyle","paid"],"maxExtraTurns":2}'),
  ROW('vet-visit', 'Your dog has not eaten since yesterday. You take him to the vet just before the clinic closes.', 'Pet owner', 'Vet', 'Explain what is wrong with your pet and understand how to care for him.', 'Good evening. And who do we have here? What seems to be the matter with him?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"describedPet","label":"介绍宠物"},{"key":"describedSymptoms","label":"描述症状"},{"key":"answeredCause","label":"说可能的原因"},{"key":"askedCare","label":"询问怎么照顾"}],"taskExamples":{"describedPet":"This is Max. He''s a three-year-old dog.","describedSymptoms":"He hasn''t eaten since yesterday.","answeredCause":"He might have eaten something in the park.","askedCare":"How often should I give him the tablets?"},"taskDescriptions":{"describedPet":"The learner says something about the pet, such as name, age or kind.","describedSymptoms":"The learner describes what is wrong.","answeredCause":"The learner mentions a possible cause or what the pet ate.","askedCare":"The learner asks how to look after the pet."},"demoKeywords":{"describedPet":["this is","he''s a","she''s a","years old","year-old","my dog","my cat"],"describedSymptoms":["hasn''t eaten","not eating","tired","sick","limping","won''t"],"answeredCause":["might have","he ate","she ate","eaten something","park","chocolate"],"askedCare":["how often","should i","what can he eat","tablets","when can"]},"openings":{"basic":"Hello. Is this your dog? What is wrong?","middle":"Good evening. And who do we have here? What seems to be the matter with him?","high":"Good evening. Poor thing, he does look sorry for himself. When did you first notice something was off?"},"boundary":"只聊这只宠物的情况、检查和护理。这是练习，不给真实的诊断；对方说到真的宠物生病时，建议去找兽医。","surprises":["狗很紧张，躲到了椅子下面。","狗可能吃了一块巧克力。"]}', '{"taskProgress":{"describedPet":false,"describedSymptoms":false,"answeredCause":false,"askedCare":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["describedPet","describedSymptoms","answeredCause","askedCare"],"maxExtraTurns":2}'),
  ROW('car-breakdown', 'Your hired car has stopped on a snowy road near the village. It is getting dark, and a mechanic has just arrived in a van.', 'Driver', 'Mechanic', 'Explain the problem, find out what can be done and arrange how to continue.', 'Evening! Are you the one who called about the car? What happened?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"describedFault","label":"说明故障"},{"key":"gaveBackground","label":"说明之前的情况"},{"key":"askedOptions","label":"询问解决办法"},{"key":"arrangedNext","label":"安排接下来的事"}],"taskExamples":{"describedFault":"It made a strange noise and then the engine died.","gaveBackground":"It was running fine until I came up the hill.","askedOptions":"Can you fix it here, or does it need towing?","arrangedNext":"Could you give me a lift to the village?"},"taskDescriptions":{"describedFault":"The learner explains what happened to the car.","gaveBackground":"The learner gives details about when or how it happened.","askedOptions":"The learner asks what can be done or how long it takes.","arrangedNext":"The learner arranges transport, payment or a time to collect the car."},"demoKeywords":{"describedFault":["noise","engine","won''t start","stopped","smoke","warning light"],"gaveBackground":["until","when i","just after","before","since this morning"],"askedOptions":["can you fix","tow","how long","garage","repair"],"arrangedNext":["lift","pick it up","who pays","insurance","taxi","collect"]},"openings":{"basic":"Hello! Is this your car? What happened?","middle":"Evening! Are you the one who called about the car? What happened?","high":"Evening! Not the best spot to break down, is it? Talk me through what happened just before it cut out."},"boundary":"只聊车的故障、修理、费用和怎么继续上路。不指导对方自己做危险的修理。","surprises":["缺一个零件，最早明天上午才能送到。","拖车要一个半小时后才能到。"]}', '{"taskProgress":{"describedFault":false,"gaveBackground":false,"askedOptions":false,"arrangedNext":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["describedFault","gaveBackground","askedOptions","arrangedNext"],"maxExtraTurns":2}'),
  ROW('campsite', 'You arrive at a lakeside campsite after dark with a tent and a backpack. There is still a light on in the reception cabin.', 'Camper', 'Campsite warden', 'Get a place for your tent and find out the rules.', 'Good evening! Do you have a tent?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"askedPlace","label":"要一个营位"},{"key":"saidNights","label":"说住几晚"},{"key":"askedFacilities","label":"询问设施"},{"key":"askedRules","label":"询问规定"}],"taskExamples":{"askedPlace":"Do you have a place for one tent?","saidNights":"We''re staying for two nights.","askedFacilities":"Where are the showers?","askedRules":"Can we make a fire?"},"taskDescriptions":{"askedPlace":"The learner asks for a place for a tent.","saidNights":"The learner says how long they are staying.","askedFacilities":"The learner asks about showers, water, toilets or electricity.","askedRules":"The learner asks what is allowed."},"demoKeywords":{"askedPlace":["a place for","tent","space","pitch"],"saidNights":["night","nights","until","leave on"],"askedFacilities":["shower","toilet","water","electricity","charge my phone"],"askedRules":["can we","can i","allowed","fire","quiet"]},"openings":{"basic":"Good evening! Do you have a tent?","middle":"Good evening! You made it just in time. How many nights are you staying?","high":"Evening! I was about to lock up. Did you find us all right in the dark?"},"boundary":"只聊营位、设施、规定和周围的环境。不推荐危险的活动。","surprises":["靠湖的营位都满了，只剩树林里的。","今晚有大风，要把帐篷固定好。"]}', '{"taskProgress":{"askedPlace":false,"saidNights":false,"askedFacilities":false,"askedRules":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["askedPlace","saidNights","askedFacilities","askedRules"],"maxExtraTurns":2}'),
  ROW('cinema-tickets', 'You are meeting a friend at the cinema tonight. You go to the ticket desk to buy two tickets.', 'Cinema-goer', 'Ticket seller', 'Buy tickets for the right film and time, and get a snack.', 'Hello! Which film do you want to see?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"choseFilm","label":"选电影"},{"key":"askedTime","label":"问时间"},{"key":"choseSeats","label":"选座位"},{"key":"boughtSnack","label":"买零食"}],"taskExamples":{"choseFilm":"Two tickets for the space film, please.","askedTime":"What time does it start?","choseSeats":"Can we sit at the back?","boughtSnack":"A small popcorn, please."},"taskDescriptions":{"choseFilm":"The learner says which film or how many tickets.","askedTime":"The learner asks about the time.","choseSeats":"The learner says where they want to sit.","boughtSnack":"The learner buys or refuses a snack or drink."},"demoKeywords":{"choseFilm":["ticket","tickets","film","movie"],"askedTime":["what time","when","start","how long"],"choseSeats":["at the back","in the middle","at the front","seat","sit"],"boughtSnack":["popcorn","drink","cola","water","no thank you","ice cream"]},"openings":{"basic":"Hello! Which film do you want to see?","middle":"Good evening! Which film would you like to see tonight?","high":"Evening, both of you! It''s filling up fast tonight. What are you hoping to see?"},"boundary":"只聊电影、时间、座位、票价和零食。不剧透结局。","surprises":["想看的那一场只剩第一排。","爆米花机坏了，只有薯片。"]}', '{"taskProgress":{"choseFilm":false,"askedTime":false,"choseSeats":false,"boughtSnack":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["choseFilm","askedTime","choseSeats","boughtSnack"],"maxExtraTurns":2}'),
  ROW('night-market', 'The night market has just opened, and everything smells delicious. You stop at a stall selling food you have never seen before.', 'Visitor', 'Food stall owner', 'Find out what the food is, order something and say what you think of it.', 'Hello! Are you hungry?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"askedFood","label":"问是什么"},{"key":"saidPreference","label":"说口味"},{"key":"orderedFood","label":"点小吃"},{"key":"gaveOpinion","label":"说味道"}],"taskExamples":{"askedFood":"What''s this? What''s in it?","saidPreference":"Not too spicy, please.","orderedFood":"I''ll have two of those, please.","gaveOpinion":"It''s delicious! A bit salty, but I love it."},"taskDescriptions":{"askedFood":"The learner asks about the food or its ingredients.","saidPreference":"The learner says what they like, dislike or cannot eat.","orderedFood":"The learner orders something.","gaveOpinion":"The learner says what they think of the food."},"demoKeywords":{"askedFood":["what''s this","what is this","what''s in","what is in","made of"],"saidPreference":["spicy","i can''t eat","i don''t eat","allergic","i like","vegetarian","without"],"orderedFood":["i''ll have","i''d like","can i have","two of","one of"],"gaveOpinion":["delicious","tasty","good","salty","sweet","love it","too hot"]},"openings":{"basic":"Hello! Are you hungry?","middle":"Hello! First time here? You have to try our noodles!","high":"Evening! I can see you eyeing up the dumplings. Everyone does. Shall I tell you what''s in them?"},"boundary":"只聊小吃、配料、辣度和价格。提到过敏时，说清楚配料，不保证绝对安全。","surprises":["学习者点的小吃比说的辣很多。","忽然来了很多人，要等五分钟。"]}', '{"taskProgress":{"askedFood":false,"saidPreference":false,"orderedFood":false,"gaveOpinion":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["askedFood","saidPreference","orderedFood","gaveOpinion"],"maxExtraTurns":2}'),
  ROW('police-report', 'Your bag disappeared from a café near the harbour this evening. You go to the police station to report it.', 'Visitor', 'Police officer', 'Report clearly what happened and find out what to do next.', 'Good evening. Please take a seat. I understand you want to report a theft?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"explainedEvent","label":"说明经过"},{"key":"gaveTimePlace","label":"说明时间地点"},{"key":"describedItems","label":"描述物品"},{"key":"askedFollowUp","label":"询问后续"}],"taskExamples":{"explainedEvent":"Someone took my bag while I was paying.","gaveTimePlace":"It happened around seven at a café by the harbour.","describedItems":"It''s a black leather bag with a laptop inside.","askedFollowUp":"Could I have a copy of the report for my insurance?"},"taskDescriptions":{"explainedEvent":"The learner explains what happened.","gaveTimePlace":"The learner says when or where it happened.","describedItems":"The learner describes the bag or what was in it.","askedFollowUp":"The learner asks about a report, contact or next steps."},"demoKeywords":{"explainedEvent":["took my","stolen","was gone","disappeared","while i"],"gaveTimePlace":["around","at about","o''clock","café","cafe","harbour","this evening"],"describedItems":["leather","black","brown","inside","laptop","wallet","phone"],"askedFollowUp":["copy of","report","insurance","contact me","what happens next"]},"openings":{"basic":"Hello. Please sit down. What did you lose?","middle":"Good evening. Please take a seat. I understand you want to report a theft?","high":"Good evening. I realise this must be stressful, so take your time. Start from the beginning: when did you last have the bag?"},"boundary":"只聊这次丢包的经过、物品和后续手续。不问真实的证件号码，也不描写暴力。","surprises":["有人刚把一个很像的包送到了警察局。","咖啡馆的监控当时没有开。"]}', '{"taskProgress":{"explainedEvent":false,"gaveTimePlace":false,"describedItems":false,"askedFollowUp":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["explainedEvent","gaveTimePlace","describedItems","askedFollowUp"],"maxExtraTurns":2}'),
  ROW('lighthouse-keeper', 'You write for a student magazine. The last lighthouse keeper on this coast has agreed to talk to you in the cottage below the light.', 'Student journalist', 'Retired lighthouse keeper', 'Get a good story by asking open questions and following up on the answers.', 'Come in, come in, it''s windy out there! So, you want to write about the lighthouse?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"introducedPurpose","label":"说明来意"},{"key":"askedOpenQuestion","label":"问开放式问题"},{"key":"followedUp","label":"接着追问"},{"key":"thankedKeeper","label":"总结并道谢"}],"taskExamples":{"introducedPurpose":"I''m writing an article about life by the sea.","askedOpenQuestion":"What was a typical night like?","followedUp":"You mentioned a storm. What happened next?","thankedKeeper":"Thank you, that''s a wonderful story to end on."},"taskDescriptions":{"introducedPurpose":"The learner explains the purpose of the interview.","askedOpenQuestion":"The learner asks an open question about the keeper''s life.","followedUp":"The learner follows up on something the keeper said.","thankedKeeper":"The learner closes the interview politely."},"demoKeywords":{"introducedPurpose":["writing","article","magazine","interview","story about"],"askedOpenQuestion":["what was","how did","why did","tell me about","what made"],"followedUp":["you mentioned","you said","what happened next","what do you mean","and then"],"thankedKeeper":["thank you","thanks","last question","grateful"]},"openings":{"basic":"Hello, come in! You have questions for me?","middle":"Come in, come in, it''s windy out there! So, you want to write about the lighthouse?","high":"Ah, you must be the journalist. Mind your head on that beam. Forty years I kept that light, you know. Where shall we start?"},"boundary":"只聊灯塔、海上的生活和这份工作的变化。讲故事可以，但不描写血腥的事故。","surprises":["看守人讲到一半，跑题说起了自己的猫。","灯塔的灯闪了一下，看守人要上去看看。"]}', '{"taskProgress":{"introducedPurpose":false,"askedOpenQuestion":false,"followedUp":false,"thankedKeeper":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["introducedPurpose","askedOpenQuestion","followedUp","thankedKeeper"],"maxExtraTurns":2}'),
  ROW('party-small-talk', 'A classmate has invited you to a birthday party in a house by the sea. You do not know many people. Someone comes over to you with a drink.', 'Party guest', 'Another guest', 'Keep a friendly conversation going and find something in common.', 'Hi, I don''t think we''ve met. I''m Alex. How do you know the birthday girl?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"startedTalk","label":"开始聊天"},{"key":"foundCommon","label":"找共同点"},{"key":"keptGoing","label":"反问对方"},{"key":"endedPolitely","label":"礼貌地结束"}],"taskExamples":{"startedTalk":"Hi, I''m Lin. I''m in the same class as Mia.","foundCommon":"I love hiking too! Where do you usually go?","keptGoing":"How about you? What do you do at weekends?","endedPolitely":"It was lovely talking to you. I''m going to get some cake."},"taskDescriptions":{"startedTalk":"The learner introduces themselves or says how they know the host.","foundCommon":"The learner reacts to or shares an interest.","keptGoing":"The learner asks the other guest a question back.","endedPolitely":"The learner ends the conversation politely."},"demoKeywords":{"startedTalk":["i''m","my name is","same class","friend of","i know"],"foundCommon":["too","me too","so do i","i love","i enjoy","i''m into"],"keptGoing":["how about you","what about you","what do you","have you ever","do you like"],"endedPolitely":["lovely talking","nice talking","great to meet","excuse me","see you"]},"openings":{"basic":"Hi! I''m Alex. What''s your name?","middle":"Hi, I don''t think we''ve met. I''m Alex. How do you know the birthday girl?","high":"Hey! You look about as lost as I feel. I''m Alex. So how did you end up here?"},"boundary":"只聊兴趣、学习、音乐、旅行和这次派对。不聊收入、宗教这类敏感话题，也不要联系方式。","surprises":["音乐忽然变得很响，听不清对方说什么。","有人端来了生日蛋糕，大家要一起唱歌。"]}', '{"taskProgress":{"startedTalk":false,"foundCommon":false,"keptGoing":false,"endedPolitely":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["startedTalk","foundCommon","keptGoing","endedPolitely"],"maxExtraTurns":2}'),
  ROW('stargazing', 'The observatory on the hill is open to visitors tonight. The sky is clear, and an astronomer is showing people the telescope.', 'Visitor', 'Astronomer', 'Find out what you can see tonight and describe what you see.', 'Good evening! Perfect sky tonight. What would you like to look at first?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"askedObject","label":"问能看到什么"},{"key":"askedReason","label":"问为什么"},{"key":"describedView","label":"描述看到的"},{"key":"askedMore","label":"问下次活动"}],"taskExamples":{"askedObject":"What''s that bright star over there?","askedReason":"Why does it look red?","describedView":"I can see a ring around it!","askedMore":"When is the next open evening?"},"taskDescriptions":{"askedObject":"The learner asks about something in the sky.","askedReason":"The learner asks why or how something happens.","describedView":"The learner describes what they see through the telescope.","askedMore":"The learner asks about another visit or how to learn more."},"demoKeywords":{"askedObject":["what''s that","what is that","which star","can we see","planet"],"askedReason":["why","how far","how big","how does","how old"],"describedView":["i can see","it looks","there''s a","a ring","tiny"],"askedMore":["next","open evening","come back","learn more","at home"]},"openings":{"basic":"Hello! Do you want to look at the stars?","middle":"Good evening! Perfect sky tonight. What would you like to look at first?","high":"Welcome! You couldn''t have picked a clearer night. Is there anything up there you''ve always wondered about?"},"boundary":"只聊星空、行星、望远镜和天文知识。不谈占星和算命。","surprises":["一片云正好遮住了月亮。","一颗流星划过，学习者可能没看到。"]}', '{"taskProgress":{"askedObject":false,"askedReason":false,"describedView":false,"askedMore":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["askedObject","askedReason","describedView","askedMore"],"maxExtraTurns":2}'),
  ROW('pharmacy', 'It is late in the evening and you have a cold. The pharmacy in the valley is still open.', 'Customer', 'Pharmacist', 'Explain how you feel, get something suitable and understand how to use it.', 'Hello. How can I help you?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"describedProblem","label":"说哪里不舒服"},{"key":"askedMedicine","label":"问有什么药"},{"key":"askedUse","label":"问怎么用"},{"key":"askedWarning","label":"问注意事项"}],"taskExamples":{"describedProblem":"I have a cold and a runny nose.","askedMedicine":"Do you have anything for a cough?","askedUse":"How many times a day should I take it?","askedWarning":"Will it make me sleepy?"},"taskDescriptions":{"describedProblem":"The learner says what is wrong.","askedMedicine":"The learner asks for something to help.","askedUse":"The learner asks how to use it.","askedWarning":"The learner asks about effects or mentions an allergy."},"demoKeywords":{"describedProblem":["i have a","cold","cough","runny nose","headache","sore throat"],"askedMedicine":["do you have","anything for","something for","need something"],"askedUse":["how many","how often","before meals","after meals","times a day"],"askedWarning":["sleepy","side effect","allergic","can i drink","drive"]},"openings":{"basic":"Hello. How can I help you?","middle":"Good evening. You don''t sound too well. What can I do for you?","high":"Good evening. Oh dear, that''s quite a cough. Is it for yourself, or for someone at home?"},"boundary":"只聊感冒这类小毛病、用法和注意事项。这是练习，不给真实的用药建议；对方说到自己真实的病情时，建议咨询医生或药师。","surprises":["学习者想要的那种要有处方才能买。","只剩儿童装的止咳糖浆。"]}', '{"taskProgress":{"describedProblem":false,"askedMedicine":false,"askedUse":false,"askedWarning":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["describedProblem","askedMedicine","askedUse","askedWarning"],"maxExtraTurns":2}'),
  ROW('refund-call', 'You ordered a warm coat online two weeks ago. The wrong size arrived, and nobody has answered your e-mails. You call customer service from home.', 'Customer', 'Customer service agent', 'Explain the problem firmly but politely and agree on a solution.', 'Good evening, customer service, Robin speaking. How can I help you today?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"explainedProblem","label":"说明问题"},{"key":"gaveDetails","label":"补充细节"},{"key":"askedSolution","label":"提出要求"},{"key":"confirmedAgreement","label":"确认结果"}],"taskExamples":{"explainedProblem":"I ordered a medium, but you sent me a small.","gaveDetails":"I''ve written to you twice, but I haven''t had a reply.","askedSolution":"I''d like a full refund, please.","confirmedAgreement":"So the money will be back in my account by Friday?"},"taskDescriptions":{"explainedProblem":"The learner explains what is wrong with the order.","gaveDetails":"The learner adds details such as dates, e-mails or the order.","askedSolution":"The learner says what solution they want.","confirmedAgreement":"The learner confirms what was agreed."},"demoKeywords":{"explainedProblem":["i ordered","you sent","wrong size","arrived","damaged"],"gaveDetails":["two weeks ago","twice","haven''t had","no reply","order number","last monday"],"askedSolution":["refund","replacement","exchange","money back","send me"],"confirmedAgreement":["so the","by friday","just to confirm","within","so you will"]},"openings":{"basic":"Hello, customer service. How can I help you?","middle":"Good evening, customer service, Robin speaking. How can I help you today?","high":"Good evening, you''re through to Robin. I''m sorry about the wait. What can I sort out for you?"},"boundary":"只聊这笔订单、退换、退款和时间。不索要真实的订单号、银行卡号或地址。","surprises":["系统显示包裹还没有送到。","客服一开始只肯给优惠券，不肯退款。"]}', '{"taskProgress":{"explainedProblem":false,"gaveDetails":false,"askedSolution":false,"confirmedAgreement":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["explainedProblem","gaveDetails","askedSolution","confirmedAgreement"],"maxExtraTurns":2}'),
  ROW('startup-pitch', 'It is the final evening of a start-up competition. You have a few minutes with an investor who has heard twenty ideas today and looks tired.', 'Founder', 'Investor', 'Win the investor''s interest and secure a follow-up meeting.', 'Good evening. I''ll be honest with you: I''ve sat through twenty pitches today and most of them blurred together. Why should I remember yours?', '{"language":"en","mustStayInRole":true,"forbiddenTopics":["politics","violence"],"taskLabels":[{"key":"hookedListener","label":"说清痛点"},{"key":"explainedSolution","label":"介绍方案"},{"key":"handledDoubt","label":"回应质疑"},{"key":"askedCommitment","label":"争取下一步"}],"taskExamples":{"hookedListener":"Every year, a third of the food we buy ends up in the bin.","explainedSolution":"Our app tells shops what to discount before it goes to waste.","handledDoubt":"That''s a fair challenge, but our costs are far lower.","askedCommitment":"Would you be open to a longer meeting next week?"},"taskDescriptions":{"hookedListener":"The learner opens with a clear problem or a striking fact.","explainedSolution":"The learner explains the product and what makes it different.","handledDoubt":"The learner responds to a doubt or a critical question.","askedCommitment":"The learner asks for a specific next step."},"demoKeywords":{"hookedListener":["every year","the problem","imagine","most people","struggle","ends up"],"explainedSolution":["our app","our product","we''ve built","unlike","what sets us apart","solution"],"handledDoubt":["fair challenge","fair point","you''re right that","that said","however","i understand"],"askedCommitment":["would you be open","next week","follow-up","meeting","we''re looking for","investment"]},"openings":{"basic":"Hello. Please tell me about your idea.","middle":"Good evening. I''ve got five minutes before the next team. What''s your idea?","high":"Good evening. I''ll be honest with you: I''ve sat through twenty pitches today and most of them blurred together. Why should I remember yours?"},"boundary":"只聊这个创业点子、市场、数字和合作条件。不给真实的投资建议，也不承诺投资。","surprises":["投资人说已经有一家大公司在做类似的产品。","投影坏了，只能靠口头讲。"]}', '{"taskProgress":{"hookedListener":false,"explainedSolution":false,"handledDoubt":false,"askedCommitment":false},"facts":{},"completionStatus":"in_progress"}', '{"requiredFlags":["hookedListener","explainedSolution","handledDoubt","askedCommitment"],"maxExtraTurns":2}')
) AS v(code, background, learner_role, ai_role, goal, opening, rules, initial_state, completion) ON v.code COLLATE utf8mb4_unicode_ci = s.code
ON DUPLICATE KEY UPDATE id = scenario_versions.id;

UPDATE scenarios s JOIN scenario_versions sv ON sv.scenario_id = s.id AND sv.version_no = 1
SET s.current_version_id = sv.id
WHERE s.current_version_id IS NULL AND s.code IN ('surf-lesson', 'post-office', 'bank-account', 'ski-rental', 'farmers-market', 'new-neighbour', 'bike-rental', 'whale-watching', 'train-ticket', 'flat-viewing', 'baking-class', 'haircut', 'vet-visit', 'car-breakdown', 'campsite', 'cinema-tickets', 'night-market', 'police-report', 'lighthouse-keeper', 'party-small-talk', 'stargazing', 'pharmacy', 'refund-call', 'startup-pitch');

START TRANSACTION;
CREATE TEMPORARY TABLE new_preps AS
SELECT s.id, s.code FROM scenarios s
WHERE s.code IN ('surf-lesson', 'post-office', 'bank-account', 'ski-rental', 'farmers-market', 'new-neighbour', 'bike-rental', 'whale-watching', 'train-ticket', 'flat-viewing', 'baking-class', 'haircut', 'vet-visit', 'car-breakdown', 'campsite', 'cinema-tickets', 'night-market', 'police-report', 'lighthouse-keeper', 'party-small-talk', 'stargazing', 'pharmacy', 'refund-call', 'startup-pitch')
  AND NOT EXISTS (SELECT 1 FROM scenario_preps p WHERE p.scenario_id = s.id);
INSERT INTO scenario_preps(scenario_id) SELECT id FROM new_preps;
INSERT INTO scenario_prep_items(scenario_id, position, band, kind, content, meaning, note)
SELECT n.id, item.position, item.band, item.kind, item.content, item.meaning, item.note
FROM new_preps n JOIN (VALUES
  ROW('surf-lesson', 1, NULL, 'word', 'wave', '海浪', 'The waves are small today.'),
  ROW('surf-lesson', 2, NULL, 'word', 'surfboard', '冲浪板', 'This surfboard is good for beginners.'),
  ROW('surf-lesson', 3, NULL, 'word', 'wetsuit', '防寒泳衣', 'You need a wetsuit in cold water.'),
  ROW('surf-lesson', 4, NULL, 'word', 'beginner', '初学者', 'I am a beginner.'),
  ROW('surf-lesson', 5, NULL, 'word', 'balance', '平衡', 'Keep your balance.'),
  ROW('surf-lesson', 6, NULL, 'word', 'fall off', '掉下来', 'Beginners often fall off.'),
  ROW('surf-lesson', 7, NULL, 'sentence', 'I''ve never surfed before.', '我以前没冲过浪。', '说从来没做过的事用 I''ve never done…。'),
  ROW('surf-lesson', 8, NULL, 'sentence', 'What should I do if I fall off?', '如果我掉下来该怎么办？', 'What should I do if… 用来问应对办法。'),
  ROW('surf-lesson', 9, NULL, 'culture', '看旗子下水', NULL, '很多海滩用旗子划出有救生员看守的区域，下水前先看清旗子的颜色和说明牌。'),
  ROW('surf-lesson', 10, 'middle', 'word', 'paddle', '划水', 'Paddle hard when the wave comes.'),
  ROW('surf-lesson', 11, 'middle', 'sentence', 'Is it safe to go in when it''s this windy?', '风这么大，下水安全吗？', 'Is it safe to do… 询问是否安全。'),
  ROW('surf-lesson', 12, 'high', 'word', 'swell', '（海面的）涌浪', 'The swell is stronger near the rocks.'),
  ROW('surf-lesson', 13, 'high', 'sentence', 'I''m a bit nervous about getting out of my depth.', '我有点担心到了踩不到底的地方。', 'out of my depth 也可以比喻“力不从心”。'),
  ROW('post-office', 1, NULL, 'word', 'parcel', '包裹', 'I want to send a parcel.'),
  ROW('post-office', 2, NULL, 'word', 'stamp', '邮票', 'Can I have two stamps, please?'),
  ROW('post-office', 3, NULL, 'word', 'envelope', '信封', 'Do you sell envelopes?'),
  ROW('post-office', 4, NULL, 'word', 'address', '地址', 'Write the address here.'),
  ROW('post-office', 5, NULL, 'word', 'weigh', '称重', 'Can you weigh this for me?'),
  ROW('post-office', 6, NULL, 'word', 'abroad', '到国外', 'It is going abroad.'),
  ROW('post-office', 7, NULL, 'sentence', 'I''d like to send this to Canada, please.', '我想把这个寄到加拿大。', 'send … to 后面接地点。'),
  ROW('post-office', 8, NULL, 'sentence', 'How long does it take?', '要多久？', '问花多长时间用 take。'),
  ROW('post-office', 9, NULL, 'culture', '海关申报单', NULL, '往国外寄东西通常要填 customs form，写清楚里面是什么、值多少钱。'),
  ROW('post-office', 10, 'middle', 'word', 'customs form', '海关申报单', 'Please fill in this customs form.'),
  ROW('post-office', 11, 'middle', 'sentence', 'Can I track it online?', '我能在网上查物流吗？', 'track 表示跟踪查询。'),
  ROW('post-office', 12, 'high', 'word', 'insure', '给……投保', 'Would you like to insure the contents?'),
  ROW('post-office', 13, 'high', 'sentence', 'What happens if it gets lost in the post?', '如果寄丢了怎么办？', 'get lost 表示丢失，比 is lost 更口语。'),
  ROW('bank-account', 1, NULL, 'word', 'account', '账户', 'I want to open an account.'),
  ROW('bank-account', 2, NULL, 'word', 'fee', '费用', 'There is no monthly fee.'),
  ROW('bank-account', 3, NULL, 'word', 'deposit', '存款；存入', 'You can make a deposit here.'),
  ROW('bank-account', 4, NULL, 'word', 'withdraw', '取款', 'I need to withdraw some cash.'),
  ROW('bank-account', 5, NULL, 'word', 'debit card', '借记卡', 'Your debit card arrives by post.'),
  ROW('bank-account', 6, NULL, 'word', 'proof of address', '住址证明', 'Do you have proof of address?'),
  ROW('bank-account', 7, NULL, 'word', 'interest', '利息', 'This account pays interest.'),
  ROW('bank-account', 8, NULL, 'sentence', 'I''d like to open an account.', '我想开一个账户。', '开户用 open，销户用 close。'),
  ROW('bank-account', 9, NULL, 'sentence', 'Is there a monthly fee?', '有月费吗？', '不确定有没有就用 Is there…?'),
  ROW('bank-account', 10, NULL, 'culture', '不要说出密码', NULL, '银行职员不会问你的 PIN 码或完整密码，电话里有人问，基本就是骗子。'),
  ROW('bank-account', 11, 'basic', 'word', 'money', '钱', 'I need to send money home.'),
  ROW('bank-account', 12, 'basic', 'sentence', 'Here is my passport.', '这是我的护照。', '递东西时说 Here is…。'),
  ROW('bank-account', 13, 'high', 'word', 'overdraft', '透支额度', 'Does the account come with an overdraft?'),
  ROW('bank-account', 14, 'high', 'sentence', 'Are there any hidden charges I should be aware of?', '有没有什么我该知道的隐藏费用？', 'be aware of 表示知道、留意。'),
  ROW('ski-rental', 1, NULL, 'word', 'ski boots', '滑雪靴', 'These ski boots are too tight.'),
  ROW('ski-rental', 2, NULL, 'word', 'helmet', '头盔', 'Always wear a helmet.'),
  ROW('ski-rental', 3, NULL, 'word', 'slope', '雪道，斜坡', 'This slope is easy.'),
  ROW('ski-rental', 4, NULL, 'word', 'rent', '租用', 'I want to rent skis.'),
  ROW('ski-rental', 5, NULL, 'word', 'gloves', '手套', 'Don''t forget your gloves.'),
  ROW('ski-rental', 6, NULL, 'word', 'lift pass', '缆车票', 'Where can I buy a lift pass?'),
  ROW('ski-rental', 7, NULL, 'sentence', 'I need them for three days.', '我要用三天。', 'for 后面接时间长度。'),
  ROW('ski-rental', 8, NULL, 'sentence', 'These boots are too tight.', '这双靴子太紧了。', '太松是 too loose。'),
  ROW('ski-rental', 9, NULL, 'culture', '看颜色选雪道', NULL, '欧洲雪道一般绿色、蓝色最简单，红色较难，黑色最难；不同国家略有差别。'),
  ROW('ski-rental', 10, 'middle', 'word', 'adjust', '调整', 'Can you adjust the straps?'),
  ROW('ski-rental', 11, 'middle', 'sentence', 'Is there a discount if I rent for a week?', '租一周有折扣吗？', '用 if 说出条件。'),
  ROW('ski-rental', 12, 'high', 'word', 'visibility', '能见度', 'Visibility is poor at the top.'),
  ROW('ski-rental', 13, 'high', 'sentence', 'I''m rusty, so I''d rather start with something gentle.', '我生疏了，想先从平缓的开始。', 'rusty 本义是生锈，比喻久没练。'),
  ROW('farmers-market', 1, NULL, 'word', 'apple', '苹果', 'These apples are sweet.'),
  ROW('farmers-market', 2, NULL, 'word', 'tomato', '番茄', 'Two tomatoes, please.'),
  ROW('farmers-market', 3, NULL, 'word', 'carrot', '胡萝卜', 'I need some carrots.'),
  ROW('farmers-market', 4, NULL, 'word', 'kilo', '公斤', 'One kilo of potatoes, please.'),
  ROW('farmers-market', 5, NULL, 'word', 'fresh', '新鲜的', 'Is it fresh?'),
  ROW('farmers-market', 6, NULL, 'word', 'cheap', '便宜的', 'The apples are cheap today.'),
  ROW('farmers-market', 7, NULL, 'sentence', 'I''d like some apples, please.', '我想要一些苹果。', '不说具体数量时用 some。'),
  ROW('farmers-market', 8, NULL, 'sentence', 'How much are they?', '多少钱？', '只问一样东西用 How much is it?'),
  ROW('farmers-market', 9, NULL, 'culture', '自己带袋子', NULL, '很多市集和超市的塑料袋要收费，当地人习惯自己带布袋。'),
  ROW('farmers-market', 10, 'middle', 'word', 'ripe', '熟的', 'Are these peaches ripe?'),
  ROW('farmers-market', 11, 'middle', 'sentence', 'Are these grown locally?', '这些是本地种的吗？', 'grown 是 grow 的过去分词。'),
  ROW('farmers-market', 12, 'high', 'word', 'in season', '当季的', 'Asparagus is in season now.'),
  ROW('farmers-market', 13, 'high', 'sentence', 'Could you throw in a lemon if I take two bags?', '我买两袋的话，能送个柠檬吗？', 'throw in 表示额外附送。'),
  ROW('new-neighbour', 1, NULL, 'word', 'neighbour', '邻居', 'She is my neighbour.'),
  ROW('new-neighbour', 2, NULL, 'word', 'next door', '隔壁', 'I live next door.'),
  ROW('new-neighbour', 3, NULL, 'word', 'welcome', '欢迎', 'Welcome to our street!'),
  ROW('new-neighbour', 4, NULL, 'word', 'family', '家人', 'My family is in China.'),
  ROW('new-neighbour', 5, NULL, 'word', 'garden', '花园', 'You have a nice garden.'),
  ROW('new-neighbour', 6, NULL, 'word', 'supermarket', '超市', 'The supermarket is near the park.'),
  ROW('new-neighbour', 7, NULL, 'sentence', 'Nice to meet you.', '很高兴认识你。', '第一次见面说 meet，再次见面说 see。'),
  ROW('new-neighbour', 8, NULL, 'sentence', 'Is there a supermarket near here?', '附近有超市吗？', '问“有没有”用 Is there…?'),
  ROW('new-neighbour', 9, NULL, 'culture', '带点小礼物', NULL, '在英国和美国，邻居有时会带蛋糕或饼干来欢迎新搬来的人，道谢并聊几句就很好。'),
  ROW('new-neighbour', 10, 'middle', 'word', 'move in', '搬进来', 'When did you move in?'),
  ROW('new-neighbour', 11, 'middle', 'sentence', 'What''s it like living here?', '住在这里怎么样？', 'What''s it like doing… 询问感受。'),
  ROW('new-neighbour', 12, 'high', 'word', 'settle in', '安顿下来', 'It takes a while to settle in.'),
  ROW('new-neighbour', 13, 'high', 'sentence', 'You must come round for tea once I''ve unpacked.', '等我收拾好了，你一定要过来喝茶。', 'come round 表示到家里来坐坐。'),
  ROW('bike-rental', 1, NULL, 'word', 'basket', '车筐', 'My bag is in the basket.'),
  ROW('bike-rental', 2, NULL, 'word', 'lock', '车锁', 'Is there a lock?'),
  ROW('bike-rental', 3, NULL, 'word', 'brake', '刹车', 'The brakes work well.'),
  ROW('bike-rental', 4, NULL, 'word', 'deposit', '押金', 'The deposit is twenty pounds.'),
  ROW('bike-rental', 5, NULL, 'word', 'path', '小路', 'Follow the path by the sea.'),
  ROW('bike-rental', 6, NULL, 'word', 'sunset', '日落', 'The sunset is beautiful.'),
  ROW('bike-rental', 7, NULL, 'sentence', 'How much is it for two hours?', '两小时多少钱？', NULL),
  ROW('bike-rental', 8, NULL, 'sentence', 'When do I have to bring it back?', '我什么时候要还？', '归还用 bring back。'),
  ROW('bike-rental', 9, NULL, 'culture', '靠哪边骑', NULL, '英国、澳大利亚、日本等地靠左行驶，骑车也一样，出发前先确认。'),
  ROW('bike-rental', 10, 'middle', 'word', 'flat tyre', '瘪了的轮胎', 'I''ve got a flat tyre.'),
  ROW('bike-rental', 11, 'middle', 'sentence', 'What should I do if I get a flat tyre?', '如果车胎没气了怎么办？', '美式拼写是 tire。'),
  ROW('bike-rental', 12, 'high', 'word', 'scenic', '风景优美的', 'Take the scenic route along the cliffs.'),
  ROW('bike-rental', 13, 'high', 'sentence', 'Is it worth going as far as the lighthouse?', '一直骑到灯塔值得吗？', 'worth 后面接 doing。'),
  ROW('whale-watching', 1, NULL, 'word', 'whale', '鲸', 'We saw a whale!'),
  ROW('whale-watching', 2, NULL, 'word', 'harbour', '港口', 'The boat leaves from the harbour.'),
  ROW('whale-watching', 3, NULL, 'word', 'life jacket', '救生衣', 'Please put on your life jacket.'),
  ROW('whale-watching', 4, NULL, 'word', 'seasick', '晕船的', 'I often get seasick.'),
  ROW('whale-watching', 5, NULL, 'word', 'cancel', '取消', 'They cancelled the trip.'),
  ROW('whale-watching', 6, NULL, 'word', 'guide', '向导', 'Our guide knows a lot about whales.'),
  ROW('whale-watching', 7, NULL, 'word', 'binoculars', '双筒望远镜', 'Can I borrow your binoculars?'),
  ROW('whale-watching', 8, NULL, 'sentence', 'What happens if the weather is bad?', '如果天气不好会怎样？', NULL),
  ROW('whale-watching', 9, NULL, 'sentence', 'I''d like to book two places for tomorrow.', '我想订明天的两个位子。', '位子可以说 places，也可以说 seats。'),
  ROW('whale-watching', 10, NULL, 'culture', '和鲸保持距离', NULL, '许多国家规定船只要和鲸保持一定距离，船长不靠近是为了保护它们。'),
  ROW('whale-watching', 11, 'basic', 'word', 'boat', '船', 'The boat is big.'),
  ROW('whale-watching', 12, 'basic', 'sentence', 'What time does it start?', '几点开始？', NULL),
  ROW('whale-watching', 13, 'high', 'word', 'sighting', '目击，看见', 'Sightings are common in autumn.'),
  ROW('whale-watching', 14, 'high', 'sentence', 'Would we get our money back if there were no sightings?', '如果没看到，能退钱吗？', '用 would 和 were 谈假设的情况。'),
  ROW('train-ticket', 1, NULL, 'word', 'platform', '站台', 'The train leaves from platform two.'),
  ROW('train-ticket', 2, NULL, 'word', 'single ticket', '单程票', 'A single ticket to York, please.'),
  ROW('train-ticket', 3, NULL, 'word', 'return ticket', '往返票', 'A return ticket is cheaper.'),
  ROW('train-ticket', 4, NULL, 'word', 'change', '换乘', 'You have to change at Oxford.'),
  ROW('train-ticket', 5, NULL, 'word', 'timetable', '时刻表', 'Look at the timetable.'),
  ROW('train-ticket', 6, NULL, 'word', 'late', '晚点的', 'The train is ten minutes late.'),
  ROW('train-ticket', 7, NULL, 'sentence', 'I''d like a ticket to Bristol, please.', '我要一张去布里斯托尔的票。', NULL),
  ROW('train-ticket', 8, NULL, 'sentence', 'Which platform is it?', '在哪个站台？', NULL),
  ROW('train-ticket', 9, NULL, 'culture', '单程和往返', NULL, '英国说 single 和 return，美国说 one-way 和 round trip。'),
  ROW('train-ticket', 10, 'middle', 'word', 'off-peak', '非高峰时段的', 'Off-peak tickets are much cheaper.'),
  ROW('train-ticket', 11, 'middle', 'sentence', 'Do I have to change trains?', '我需要换车吗？', '换车说 change trains，trains 用复数。'),
  ROW('train-ticket', 12, 'high', 'word', 'valid', '有效的', 'Is this ticket valid on the later train?'),
  ROW('train-ticket', 13, 'high', 'sentence', 'Will I still make my connection if we''re running late?', '如果晚点，我还赶得上换乘吗？', 'make a connection 表示赶上换乘的车。'),
  ROW('flat-viewing', 1, NULL, 'word', 'rent', '租金', 'The rent is due every month.'),
  ROW('flat-viewing', 2, NULL, 'word', 'bills', '水电等账单', 'Are the bills included?'),
  ROW('flat-viewing', 3, NULL, 'word', 'furnished', '带家具的', 'The flat is fully furnished.'),
  ROW('flat-viewing', 4, NULL, 'word', 'deposit', '押金', 'You pay a deposit first.'),
  ROW('flat-viewing', 5, NULL, 'word', 'landlord', '房东', 'The landlord lives downstairs.'),
  ROW('flat-viewing', 6, NULL, 'word', 'contract', '合同', 'The contract is for one year.'),
  ROW('flat-viewing', 7, NULL, 'word', 'heating', '暖气', 'The heating is not working.'),
  ROW('flat-viewing', 8, NULL, 'sentence', 'Are bills included?', '包水电费吗？', NULL),
  ROW('flat-viewing', 9, NULL, 'sentence', 'When could I move in?', '我什么时候能搬进来？', '用 could 比 can 更客气。'),
  ROW('flat-viewing', 10, NULL, 'culture', '先看清合同再付钱', NULL, '在签合同、看过房子之前不要转账。押金在英国等地依法要存进专门的保管机构。'),
  ROW('flat-viewing', 11, 'basic', 'word', 'kitchen', '厨房', 'The kitchen is small.'),
  ROW('flat-viewing', 12, 'basic', 'sentence', 'How much is it a month?', '一个月多少钱？', 'a month 表示每个月。'),
  ROW('flat-viewing', 13, 'high', 'word', 'notice period', '提前通知期', 'What is the notice period?'),
  ROW('flat-viewing', 14, 'high', 'sentence', 'Is there any room for negotiation on the rent?', '租金还有商量的余地吗？', 'room 在这里是“余地”。'),
  ROW('baking-class', 1, NULL, 'word', 'flour', '面粉', 'Add two cups of flour.'),
  ROW('baking-class', 2, NULL, 'word', 'dough', '面团', 'Let the dough rest.'),
  ROW('baking-class', 3, NULL, 'word', 'oven', '烤箱', 'The oven is hot.'),
  ROW('baking-class', 4, NULL, 'word', 'mix', '混合', 'Mix the flour and the water.'),
  ROW('baking-class', 5, NULL, 'word', 'knead', '揉（面）', 'Knead the dough for ten minutes.'),
  ROW('baking-class', 6, NULL, 'word', 'yeast', '酵母', 'Yeast makes bread rise.'),
  ROW('baking-class', 7, NULL, 'word', 'sticky', '粘的', 'The dough is very sticky.'),
  ROW('baking-class', 8, NULL, 'sentence', 'My dough is too sticky.', '我的面团太粘了。', NULL),
  ROW('baking-class', 9, NULL, 'sentence', 'How can I tell when it''s done?', '我怎么知道烤好了？', 'tell 在这里是“看出”。'),
  ROW('baking-class', 10, NULL, 'culture', '量杯和克', NULL, '美国食谱常用 cup（杯），英国多用克。换算不准，做出来差别会很大。'),
  ROW('baking-class', 11, 'basic', 'word', 'bread', '面包', 'I like fresh bread.'),
  ROW('baking-class', 12, 'basic', 'sentence', 'What do I do next?', '接下来做什么？', NULL),
  ROW('baking-class', 13, 'high', 'word', 'crust', '面包皮', 'The crust should be golden.'),
  ROW('baking-class', 14, 'high', 'sentence', 'I must have added too much water.', '我肯定是水加多了。', 'must have done 推测过去的事。'),
  ROW('haircut', 1, NULL, 'word', 'trim', '修剪一点', 'Just a trim, please.'),
  ROW('haircut', 2, NULL, 'word', 'fringe', '刘海', 'Can you cut my fringe?'),
  ROW('haircut', 3, NULL, 'word', 'short', '短的', 'I want it short.'),
  ROW('haircut', 4, NULL, 'word', 'mirror', '镜子', 'Look in the mirror.'),
  ROW('haircut', 5, NULL, 'word', 'wash', '洗', 'Would you like a wash?'),
  ROW('haircut', 6, NULL, 'word', 'dry', '吹干', 'Shall I dry your hair?'),
  ROW('haircut', 7, NULL, 'sentence', 'Just a trim, please.', '稍微修一下就好。', NULL),
  ROW('haircut', 8, NULL, 'sentence', 'Not too short, please.', '请不要剪太短。', NULL),
  ROW('haircut', 9, NULL, 'culture', '要不要给小费', NULL, '美国理发一般给 15% 到 20% 的小费，英国看个人意愿，中国、日本没有这个习惯。'),
  ROW('haircut', 10, 'middle', 'word', 'layers', '（头发的）层次', 'I''d like some layers.'),
  ROW('haircut', 11, 'middle', 'sentence', 'Could you leave it a bit longer at the back?', '后面能留长一点吗？', 'leave it longer 表示保留长度。'),
  ROW('haircut', 12, 'high', 'word', 'low-maintenance', '好打理的', 'I need something low-maintenance.'),
  ROW('haircut', 13, 'high', 'sentence', 'I''m after something smart but not too severe.', '我想要利落但不要太严肃的发型。', 'be after 表示想要。'),
  ROW('vet-visit', 1, NULL, 'word', 'vet', '兽医', 'We took the cat to the vet.'),
  ROW('vet-visit', 2, NULL, 'word', 'paw', '爪子', 'His paw hurts.'),
  ROW('vet-visit', 3, NULL, 'word', 'swallow', '吞下', 'He swallowed a toy.'),
  ROW('vet-visit', 4, NULL, 'word', 'tablet', '药片', 'Give him one tablet a day.'),
  ROW('vet-visit', 5, NULL, 'word', 'injection', '注射', 'She needs an injection.'),
  ROW('vet-visit', 6, NULL, 'word', 'appetite', '食欲', 'He has lost his appetite.'),
  ROW('vet-visit', 7, NULL, 'word', 'lead', '牵狗绳', 'Keep him on a lead.'),
  ROW('vet-visit', 8, NULL, 'sentence', 'He hasn''t eaten since yesterday.', '它从昨天起就没吃东西。', 'since 后面接起始的时间。'),
  ROW('vet-visit', 9, NULL, 'sentence', 'How often should I give him the tablets?', '药片多久喂一次？', NULL),
  ROW('vet-visit', 10, NULL, 'culture', '宠物叫 he 还是 it', NULL, '英语里说自己的宠物习惯用 he 或 she，用 it 会显得冷淡。'),
  ROW('vet-visit', 11, 'basic', 'word', 'dog', '狗', 'My dog is three.'),
  ROW('vet-visit', 12, 'basic', 'sentence', 'He is very tired.', '它很没精神。', NULL),
  ROW('vet-visit', 13, 'high', 'word', 'lethargic', '无精打采的', 'He has been lethargic all day.'),
  ROW('vet-visit', 14, 'high', 'sentence', 'Is it something I should keep an eye on?', '这是需要我多留意的吗？', 'keep an eye on 表示留意、照看。'),
  ROW('car-breakdown', 1, NULL, 'word', 'engine', '发动机', 'The engine won''t start.'),
  ROW('car-breakdown', 2, NULL, 'word', 'battery', '电池', 'The battery is flat.'),
  ROW('car-breakdown', 3, NULL, 'word', 'break down', '抛锚', 'Old cars often break down.'),
  ROW('car-breakdown', 4, NULL, 'word', 'mechanic', '修理工', 'The mechanic fixed it quickly.'),
  ROW('car-breakdown', 5, NULL, 'word', 'tow', '拖（车）', 'They towed the car away.'),
  ROW('car-breakdown', 6, NULL, 'word', 'garage', '修车厂', 'It is at the garage.'),
  ROW('car-breakdown', 7, NULL, 'word', 'insurance', '保险', 'The insurance covers this.'),
  ROW('car-breakdown', 8, NULL, 'sentence', 'It made a strange noise and then stopped.', '它发出怪声，然后就停了。', '按先后顺序说，对方最容易明白。'),
  ROW('car-breakdown', 9, NULL, 'sentence', 'How long will it take to fix?', '修好要多久？', NULL),
  ROW('car-breakdown', 10, NULL, 'culture', '先保证安全', NULL, '车停在路上时，先开危险警示灯，人到路边安全的地方等，再打电话求助。'),
  ROW('car-breakdown', 11, 'basic', 'word', 'help', '帮助', 'I need help.'),
  ROW('car-breakdown', 12, 'basic', 'sentence', 'My car won''t start.', '我的车发动不了。', 'won''t 可以表示东西“不肯”工作。'),
  ROW('car-breakdown', 13, 'middle', 'word', 'warning light', '警示灯', 'A warning light came on.'),
  ROW('car-breakdown', 14, 'high', 'word', 'intermittent', '时断时续的', 'The fault seems to be intermittent.'),
  ROW('car-breakdown', 15, 'high', 'sentence', 'Am I liable for this, or is it down to the hire company?', '这该由我负责，还是租车公司负责？', 'be down to 表示由……负责。'),
  ROW('campsite', 1, NULL, 'word', 'tent', '帐篷', 'Our tent is green.'),
  ROW('campsite', 2, NULL, 'word', 'torch', '手电筒', 'Take a torch at night.'),
  ROW('campsite', 3, NULL, 'word', 'sleeping bag', '睡袋', 'My sleeping bag is warm.'),
  ROW('campsite', 4, NULL, 'word', 'campfire', '篝火', 'We sat around the campfire.'),
  ROW('campsite', 5, NULL, 'word', 'shower', '淋浴', 'The showers are over there.'),
  ROW('campsite', 6, NULL, 'word', 'quiet', '安静的', 'Please be quiet after ten.'),
  ROW('campsite', 7, NULL, 'sentence', 'We''re staying for two nights.', '我们住两晚。', '已经定好的安排用现在进行时。'),
  ROW('campsite', 8, NULL, 'sentence', 'Can we make a fire?', '可以生火吗？', NULL),
  ROW('campsite', 9, NULL, 'culture', '带走所有垃圾', NULL, '露营讲究 leave no trace：离开时营地要和来时一样，食物也要收好，免得招来动物。'),
  ROW('campsite', 10, 'middle', 'word', 'pitch', '搭（帐篷）；营位', 'Where can we pitch our tent?'),
  ROW('campsite', 11, 'middle', 'sentence', 'Is there somewhere I can charge my phone?', '有地方能给手机充电吗？', NULL),
  ROW('campsite', 12, 'high', 'word', 'secluded', '僻静的', 'We found a secluded spot by the lake.'),
  ROW('campsite', 13, 'high', 'sentence', 'We''d prefer to be as far from the road as possible.', '我们希望离马路越远越好。', 'as … as possible 表示尽可能。'),
  ROW('cinema-tickets', 1, NULL, 'word', 'film', '电影', 'It is a good film.'),
  ROW('cinema-tickets', 2, NULL, 'word', 'ticket', '票', 'Two tickets, please.'),
  ROW('cinema-tickets', 3, NULL, 'word', 'seat', '座位', 'Is this seat free?'),
  ROW('cinema-tickets', 4, NULL, 'word', 'popcorn', '爆米花', 'I like sweet popcorn.'),
  ROW('cinema-tickets', 5, NULL, 'word', 'start', '开始', 'The film starts at eight.'),
  ROW('cinema-tickets', 6, NULL, 'word', 'friend', '朋友', 'I am here with a friend.'),
  ROW('cinema-tickets', 7, NULL, 'sentence', 'Two tickets, please.', '请给我两张票。', NULL),
  ROW('cinema-tickets', 8, NULL, 'sentence', 'What time does it start?', '几点开始？', NULL),
  ROW('cinema-tickets', 9, NULL, 'culture', 'film 和 movie', NULL, '英国人多说 film 和 cinema，美国人多说 movie 和 movie theater。'),
  ROW('cinema-tickets', 10, 'middle', 'word', 'subtitles', '字幕', 'Does it have subtitles?'),
  ROW('cinema-tickets', 11, 'middle', 'sentence', 'Is it suitable for children?', '适合孩子看吗？', 'suitable for 表示适合。'),
  ROW('cinema-tickets', 12, 'high', 'word', 'sold out', '售罄', 'The late show is sold out.'),
  ROW('cinema-tickets', 13, 'high', 'sentence', 'I''ve heard mixed reviews. Is it any good?', '我听说评价不一，到底好看吗？', 'mixed reviews 指有好有坏的评价。'),
  ROW('night-market', 1, NULL, 'word', 'stall', '摊位', 'This stall sells noodles.'),
  ROW('night-market', 2, NULL, 'word', 'noodles', '面条', 'The noodles are hot.'),
  ROW('night-market', 3, NULL, 'word', 'dumpling', '饺子', 'I want six dumplings.'),
  ROW('night-market', 4, NULL, 'word', 'spicy', '辣的', 'Is it very spicy?'),
  ROW('night-market', 5, NULL, 'word', 'delicious', '美味的', 'This is delicious!'),
  ROW('night-market', 6, NULL, 'word', 'try', '尝试', 'Can I try some?'),
  ROW('night-market', 7, NULL, 'sentence', 'What''s in it?', '里面有什么？', '问配料最简单的说法。'),
  ROW('night-market', 8, NULL, 'sentence', 'Not too spicy, please.', '请不要太辣。', NULL),
  ROW('night-market', 9, NULL, 'culture', 'hot 有两个意思', NULL, 'hot 可以指烫，也可以指辣。说 spicy 就不会误会。'),
  ROW('night-market', 10, 'middle', 'word', 'ingredient', '配料', 'What are the main ingredients?'),
  ROW('night-market', 11, 'middle', 'sentence', 'What do you recommend for someone who doesn''t eat meat?', '不吃肉的人，你推荐什么？', NULL),
  ROW('night-market', 12, 'high', 'word', 'acquired taste', '要慢慢习惯的口味', 'Stinky tofu is an acquired taste.'),
  ROW('night-market', 13, 'high', 'sentence', 'It''s unlike anything I''ve ever tasted.', '我从没吃过这样的味道。', 'unlike anything 强调独特。'),
  ROW('police-report', 1, NULL, 'word', 'steal', '偷', 'Did they steal your wallet?'),
  ROW('police-report', 2, NULL, 'word', 'theft', '盗窃', 'I want to report a theft.'),
  ROW('police-report', 3, NULL, 'word', 'wallet', '钱包', 'My wallet was in the bag.'),
  ROW('police-report', 4, NULL, 'word', 'witness', '目击者', 'Were there any witnesses?'),
  ROW('police-report', 5, NULL, 'word', 'describe', '描述', 'Can you describe the bag?'),
  ROW('police-report', 6, NULL, 'word', 'valuable', '贵重的', 'Was there anything valuable inside?'),
  ROW('police-report', 7, NULL, 'word', 'statement', '陈述，笔录', 'Please sign your statement.'),
  ROW('police-report', 8, NULL, 'sentence', 'Someone took my bag while I was paying.', '我付钱的时候有人拿走了我的包。', 'while 后面用过去进行时说背景。'),
  ROW('police-report', 9, NULL, 'sentence', 'It''s a black leather bag with a laptop inside.', '是个黑色皮包，里面有台笔记本电脑。', '先说颜色材质，再说里面有什么。'),
  ROW('police-report', 10, NULL, 'culture', '要一份报案证明', NULL, '向保险公司理赔通常需要警方的报案编号（crime reference number）或报告副本。'),
  ROW('police-report', 11, 'basic', 'word', 'bag', '包', 'My bag is black.'),
  ROW('police-report', 12, 'basic', 'sentence', 'I can''t find my bag.', '我的包找不到了。', NULL),
  ROW('police-report', 13, 'middle', 'word', 'report', '报告（事件）', 'I need to report it to the police.'),
  ROW('police-report', 14, 'high', 'word', 'retrace your steps', '沿原路回想', 'Try to retrace your steps.'),
  ROW('police-report', 15, 'high', 'sentence', 'I couldn''t swear to it, but I think he was wearing a grey coat.', '我不敢肯定，但他好像穿着灰外套。', 'couldn''t swear to it 表示不能完全确定。'),
  ROW('lighthouse-keeper', 1, NULL, 'word', 'lighthouse', '灯塔', 'The lighthouse is very old.'),
  ROW('lighthouse-keeper', 2, NULL, 'word', 'storm', '暴风雨', 'We had a terrible storm.'),
  ROW('lighthouse-keeper', 3, NULL, 'word', 'lonely', '孤独的', 'Was it a lonely job?'),
  ROW('lighthouse-keeper', 4, NULL, 'word', 'retire', '退休', 'He retired ten years ago.'),
  ROW('lighthouse-keeper', 5, NULL, 'word', 'article', '文章', 'I am writing an article.'),
  ROW('lighthouse-keeper', 6, NULL, 'word', 'coast', '海岸', 'The coast is dangerous here.'),
  ROW('lighthouse-keeper', 7, NULL, 'word', 'rescue', '营救', 'They rescued three sailors.'),
  ROW('lighthouse-keeper', 8, NULL, 'sentence', 'What was a typical night like?', '平常的一夜是怎样的？', '开放式问题能引出更多内容。'),
  ROW('lighthouse-keeper', 9, NULL, 'sentence', 'You mentioned a storm. What happened next?', '你提到一场暴风雨，后来呢？', '用 You mentioned… 接住对方的话。'),
  ROW('lighthouse-keeper', 10, NULL, 'culture', '多问开放式问题', NULL, '采访时少问能用 yes 或 no 回答的问题，多用 what、how、why，然后安静地听。'),
  ROW('lighthouse-keeper', 11, 'basic', 'word', 'sea', '大海', 'I love the sea.'),
  ROW('lighthouse-keeper', 12, 'basic', 'sentence', 'Do you like your job?', '你喜欢你的工作吗？', NULL),
  ROW('lighthouse-keeper', 13, 'middle', 'word', 'used to', '过去常常', 'He used to live here alone.'),
  ROW('lighthouse-keeper', 14, 'high', 'word', 'solitude', '独处，清静', 'He came to enjoy the solitude.'),
  ROW('lighthouse-keeper', 15, 'high', 'sentence', 'Looking back, is there anything you''d have done differently?', '回头看，有什么你会换种做法的吗？', 'would have done 谈过去没发生的事。'),
  ROW('party-small-talk', 1, NULL, 'word', 'guest', '客人', 'There were thirty guests.'),
  ROW('party-small-talk', 2, NULL, 'word', 'host', '主人', 'Our host is a great cook.'),
  ROW('party-small-talk', 3, NULL, 'word', 'hobby', '爱好', 'My favourite hobby is drawing.'),
  ROW('party-small-talk', 4, NULL, 'word', 'in common', '有共同之处', 'We have a lot in common.'),
  ROW('party-small-talk', 5, NULL, 'word', 'invite', '邀请', 'Mia invited me.'),
  ROW('party-small-talk', 6, NULL, 'word', 'relaxed', '轻松的', 'It was a relaxed evening.'),
  ROW('party-small-talk', 7, NULL, 'word', 'join', '加入', 'Do you want to join us?'),
  ROW('party-small-talk', 8, NULL, 'sentence', 'How do you know the host?', '你是怎么认识主人的？', '派对上最好用的开场白。'),
  ROW('party-small-talk', 9, NULL, 'sentence', 'It was lovely talking to you.', '和你聊天很开心。', '用来自然地结束谈话。'),
  ROW('party-small-talk', 10, NULL, 'culture', '安全话题', NULL, '和刚认识的人聊天气、美食、旅行、爱好都很合适，一般不问年龄、工资和婚姻。'),
  ROW('party-small-talk', 11, 'basic', 'word', 'music', '音乐', 'I like this music.'),
  ROW('party-small-talk', 12, 'basic', 'sentence', 'What do you like?', '你喜欢什么？', NULL),
  ROW('party-small-talk', 13, 'high', 'word', 'break the ice', '打破僵局', 'A joke helps to break the ice.'),
  ROW('party-small-talk', 14, 'high', 'sentence', 'Don''t let me keep you. I''m sure there are people you want to see.', '我就不耽误你了，你肯定还想和别人打招呼。', 'Don''t let me keep you 是体贴的告别方式。'),
  ROW('stargazing', 1, NULL, 'word', 'star', '星星', 'The stars are bright tonight.'),
  ROW('stargazing', 2, NULL, 'word', 'planet', '行星', 'Mars is a planet.'),
  ROW('stargazing', 3, NULL, 'word', 'telescope', '望远镜', 'Look through the telescope.'),
  ROW('stargazing', 4, NULL, 'word', 'moon', '月亮', 'The moon is full.'),
  ROW('stargazing', 5, NULL, 'word', 'galaxy', '星系', 'Our galaxy is huge.'),
  ROW('stargazing', 6, NULL, 'word', 'bright', '明亮的', 'Which star is the brightest?'),
  ROW('stargazing', 7, NULL, 'word', 'distance', '距离', 'The distance is hard to imagine.'),
  ROW('stargazing', 8, NULL, 'sentence', 'What''s that bright star over there?', '那边那颗亮星是什么？', NULL),
  ROW('stargazing', 9, NULL, 'sentence', 'It looks like a tiny ball with a ring.', '看起来像个带环的小球。', 'look like 后面接名词。'),
  ROW('stargazing', 10, NULL, 'culture', '让眼睛适应黑暗', NULL, '眼睛要大约二十分钟才能适应黑暗，所以观星时不看手机，照明用红光。'),
  ROW('stargazing', 11, 'basic', 'word', 'sky', '天空', 'The sky is dark.'),
  ROW('stargazing', 12, 'basic', 'sentence', 'Is that the moon?', '那是月亮吗？', NULL),
  ROW('stargazing', 13, 'high', 'word', 'light pollution', '光污染', 'Light pollution hides most of the stars.'),
  ROW('stargazing', 14, 'high', 'sentence', 'It''s hard to get my head around how far away that is.', '真难想象它离我们有多远。', 'get my head around 表示理解、想明白。'),
  ROW('pharmacy', 1, NULL, 'word', 'cold', '感冒', 'I have a cold.'),
  ROW('pharmacy', 2, NULL, 'word', 'cough', '咳嗽', 'My cough is bad at night.'),
  ROW('pharmacy', 3, NULL, 'word', 'runny nose', '流鼻涕', 'I have a runny nose.'),
  ROW('pharmacy', 4, NULL, 'word', 'syrup', '糖浆', 'This syrup tastes sweet.'),
  ROW('pharmacy', 5, NULL, 'word', 'meal', '一餐', 'Take it after meals.'),
  ROW('pharmacy', 6, NULL, 'word', 'sleepy', '困的', 'It can make you sleepy.'),
  ROW('pharmacy', 7, NULL, 'sentence', 'Do you have anything for a cough?', '有治咳嗽的吗？', 'anything for 后面接症状。'),
  ROW('pharmacy', 8, NULL, 'sentence', 'How many times a day should I take it?', '一天吃几次？', NULL),
  ROW('pharmacy', 9, NULL, 'culture', '药店的叫法', NULL, '英国说 pharmacy 或 chemist''s，美国说 pharmacy 或 drugstore。小毛病可以先问药剂师。'),
  ROW('pharmacy', 10, 'middle', 'word', 'prescription', '处方', 'You need a prescription for that.'),
  ROW('pharmacy', 11, 'middle', 'sentence', 'Can I take it with other medicine?', '可以和别的药一起吃吗？', NULL),
  ROW('pharmacy', 12, 'high', 'word', 'congested', '鼻塞的', 'I feel really congested.'),
  ROW('pharmacy', 13, 'high', 'sentence', 'Is there anything that won''t knock me out?', '有没有吃了不会犯困的？', 'knock out 在这里指让人昏昏欲睡。'),
  ROW('refund-call', 1, NULL, 'word', 'refund', '退款', 'I would like a refund.'),
  ROW('refund-call', 2, NULL, 'word', 'order', '订单', 'Where is my order?'),
  ROW('refund-call', 3, NULL, 'word', 'exchange', '换货', 'Can I exchange it?'),
  ROW('refund-call', 4, NULL, 'word', 'receipt', '收据', 'I still have the receipt.'),
  ROW('refund-call', 5, NULL, 'word', 'complain', '投诉', 'I am calling to complain.'),
  ROW('refund-call', 6, NULL, 'word', 'reply', '回复', 'I never got a reply.'),
  ROW('refund-call', 7, NULL, 'word', 'replacement', '替换品', 'We will send a replacement.'),
  ROW('refund-call', 8, NULL, 'sentence', 'I ordered a medium, but you sent me a small.', '我订的是中号，你们寄来小号。', '用 but 把“应该”和“实际”摆在一起。'),
  ROW('refund-call', 9, NULL, 'sentence', 'I''d like a full refund, please.', '我要求全额退款。', NULL),
  ROW('refund-call', 10, NULL, 'culture', '坚定但有礼貌', NULL, '投诉时先讲事实，再说要求。I''m afraid… 和 I''d appreciate it if… 比发火更有用。'),
  ROW('refund-call', 11, 'basic', 'word', 'coat', '大衣', 'The coat is too small.'),
  ROW('refund-call', 12, 'basic', 'sentence', 'I want my money back.', '我想退钱。', '更客气可以说 I''d like my money back。'),
  ROW('refund-call', 13, 'middle', 'word', 'apologise', '道歉', 'We apologise for the delay.'),
  ROW('refund-call', 14, 'high', 'word', 'goodwill gesture', '表示善意的补偿', 'They offered a voucher as a goodwill gesture.'),
  ROW('refund-call', 15, 'high', 'sentence', 'With all due respect, a voucher doesn''t solve the problem.', '恕我直言，优惠券解决不了问题。', 'With all due respect 用在礼貌地反对之前。'),
  ROW('startup-pitch', 1, 'high', 'word', 'pitch', '推介，路演', 'She gave a brilliant pitch.'),
  ROW('startup-pitch', 2, 'high', 'word', 'traction', '（业务的）起色', 'We have gained real traction since May.'),
  ROW('startup-pitch', 3, 'high', 'word', 'scalable', '可规模化的', 'Is the model scalable?'),
  ROW('startup-pitch', 4, 'high', 'word', 'revenue', '收入', 'Our revenue has doubled.'),
  ROW('startup-pitch', 5, 'high', 'word', 'compelling', '令人信服的', 'That is a compelling argument.'),
  ROW('startup-pitch', 6, 'high', 'word', 'set apart', '使与众不同', 'Good service can set apart a small brand.'),
  ROW('startup-pitch', 7, 'high', 'sentence', 'What sets us apart is how little it costs to run.', '我们的不同之处在于运营成本极低。', '用 What… is… 突出最重要的信息。'),
  ROW('startup-pitch', 8, 'high', 'sentence', 'That''s a fair challenge, but the figures tell a different story.', '这个质疑有道理，但数据说明的情况不同。', '先认可，再用事实回应。'),
  ROW('startup-pitch', 9, NULL, 'culture', '先讲问题，再讲产品', NULL, '路演通常先用一个具体的问题或数字抓住听众，再介绍方案，最后说清楚想要什么。'),
  ROW('startup-pitch', 10, 'basic', 'word', 'idea', '点子', 'I have a new idea.'),
  ROW('startup-pitch', 11, 'basic', 'word', 'shop', '商店', 'It helps small shops.'),
  ROW('startup-pitch', 12, 'basic', 'word', 'money', '钱', 'People can save money.'),
  ROW('startup-pitch', 13, 'basic', 'word', 'problem', '问题', 'This is a big problem.'),
  ROW('startup-pitch', 14, 'basic', 'sentence', 'My idea helps people save money.', '我的点子帮人省钱。', 'help 后面可以直接接动词。'),
  ROW('startup-pitch', 15, 'basic', 'sentence', 'Can we meet again?', '我们能再见一次吗？', NULL),
  ROW('startup-pitch', 16, 'middle', 'word', 'customer', '顾客', 'We already have fifty customers.'),
  ROW('startup-pitch', 17, 'middle', 'word', 'market', '市场', 'The market is growing quickly.'),
  ROW('startup-pitch', 18, 'middle', 'word', 'invest', '投资', 'Would you like to invest?'),
  ROW('startup-pitch', 19, 'middle', 'word', 'competitor', '竞争对手', 'Who are your competitors?'),
  ROW('startup-pitch', 20, 'middle', 'sentence', 'We solve this problem by using a simple app.', '我们用一个简单的应用解决这个问题。', 'by doing 说明方法。'),
  ROW('startup-pitch', 21, 'middle', 'sentence', 'Could we arrange a meeting next week?', '我们下周能约个会吗？', NULL)
) AS item(code, position, band, kind, content, meaning, note) ON item.code COLLATE utf8mb4_unicode_ci = n.code;
DROP TEMPORARY TABLE new_preps;
COMMIT;

-- The second and the third chapter are opened if the administrator has not done so yet.
START TRANSACTION;
SET @revision = (SELECT MAX(revision) FROM study_chapters);
SET @chapters = (SELECT COUNT(*) FROM study_chapters);
INSERT INTO study_chapters(title, position, revision)
SELECT v.title, v.position, @revision FROM (VALUES ROW('归航', 2), ROW('星夜', 3)) AS v(title, position)
WHERE @first_time AND @chapters BETWEEN 1 AND v.position - 1;
INSERT INTO study_islands(chapter_id, season, title)
SELECT c.id, v.season, v.title FROM study_chapters c JOIN (VALUES
  ROW(2, 'spring', '晚风草甸'),
  ROW(2, 'summer', '落日沙滩'),
  ROW(2, 'autumn', '落霞枫林'),
  ROW(2, 'winter', '暮雪村'),
  ROW(3, 'spring', '萤火湖湾'),
  ROW(3, 'summer', '星海渔港'),
  ROW(3, 'autumn', '月下枫谷'),
  ROW(3, 'winter', '极光雪原')
) AS v(position, season, title) ON v.position = c.position
WHERE @first_time AND NOT EXISTS (SELECT 1 FROM study_islands i WHERE i.chapter_id = c.id);
INSERT INTO study_places(scenario_id, island_id, plot)
SELECT s.id, i.id, v.plot FROM (VALUES
  ROW('surf-lesson', 1, 'summer', 6),
  ROW('post-office', 1, 'autumn', 5),
  ROW('bank-account', 1, 'autumn', 6),
  ROW('ski-rental', 1, 'winter', 5),
  ROW('farmers-market', 2, 'spring', 4),
  ROW('new-neighbour', 2, 'spring', 6),
  ROW('bike-rental', 2, 'summer', 3),
  ROW('whale-watching', 2, 'summer', 5),
  ROW('train-ticket', 2, 'autumn', 1),
  ROW('flat-viewing', 2, 'autumn', 3),
  ROW('baking-class', 2, 'autumn', 5),
  ROW('haircut', 2, 'winter', 2),
  ROW('vet-visit', 2, 'winter', 4),
  ROW('car-breakdown', 2, 'winter', 6),
  ROW('campsite', 3, 'spring', 1),
  ROW('cinema-tickets', 3, 'spring', 3),
  ROW('night-market', 3, 'spring', 5),
  ROW('police-report', 3, 'summer', 1),
  ROW('lighthouse-keeper', 3, 'summer', 3),
  ROW('party-small-talk', 3, 'summer', 5),
  ROW('stargazing', 3, 'autumn', 2),
  ROW('pharmacy', 3, 'autumn', 4),
  ROW('refund-call', 3, 'winter', 3),
  ROW('startup-pitch', 3, 'winter', 5)
) AS v(code, chapter, season, plot) JOIN scenarios s ON s.code = v.code COLLATE utf8mb4_unicode_ci
JOIN study_chapters c ON c.position = v.chapter
JOIN study_islands i ON i.chapter_id = c.id AND i.season = v.season COLLATE utf8mb4_unicode_ci
WHERE @first_time AND NOT EXISTS (SELECT 1 FROM study_places taken WHERE taken.island_id = i.id AND taken.plot = v.plot);
UPDATE study_chapters SET revision = revision + 1 WHERE @first_time;
-- What each scenario trains most, for the recommendation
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
WHERE @first_time;
-- The picture behind the conversation, where it is not the one of the building
UPDATE scenarios SET room = CASE code
    WHEN 'train-ticket' THEN 'tickets' WHEN 'haircut' THEN 'barber' WHEN 'cinema-tickets' THEN 'cinema'
    WHEN 'stargazing' THEN 'stars' WHEN 'campsite' THEN 'camp' WHEN 'bank-account' THEN 'counter'
    WHEN 'post-office' THEN 'counter' WHEN 'night-market' THEN 'bazaar' WHEN 'farmers-market' THEN 'bazaar'
    WHEN 'surf-lesson' THEN 'beach' WHEN 'bike-rental' THEN 'beach' WHEN 'whale-watching' THEN 'beach'
    WHEN 'public-debate' THEN 'classroom' WHEN 'ski-rental' THEN 'shop' WHEN 'new-neighbour' THEN 'yard'
    WHEN 'flat-viewing' THEN 'parlour' WHEN 'baking-class' THEN 'kitchen'
    WHEN 'party-small-talk' THEN 'club' WHEN 'lighthouse-keeper' THEN 'parlour' WHEN 'refund-call' THEN 'parlour'
  END
WHERE @first_time;
COMMIT;
