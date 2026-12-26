-- Scenarios that suit every difficulty. Run in the current application database. Safe to run again.
SET @change = IF((SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'scenario_prep_items' AND column_name = 'band') = 0,
  'ALTER TABLE scenario_prep_items ADD COLUMN band VARCHAR(8) NULL AFTER note', 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;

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
