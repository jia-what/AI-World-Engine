-- Run in the current application database. Safe to run again.
-- Preparation material shown before a conversation. The revision detects simultaneous edits.
CREATE TABLE IF NOT EXISTS scenario_preps (
  scenario_id BIGINT PRIMARY KEY,
  revision    INT      NOT NULL DEFAULT 1,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_prep_scenario FOREIGN KEY (scenario_id) REFERENCES scenarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- word: content = word, meaning, note = example
-- sentence: content = English sentence, meaning, note = usage
-- culture: content = title, note = text
CREATE TABLE IF NOT EXISTS scenario_prep_items (
  scenario_id BIGINT       NOT NULL,
  position    INT          NOT NULL,
  kind        VARCHAR(16)  NOT NULL,
  content     VARCHAR(300) NOT NULL,
  meaning     VARCHAR(200) NULL,
  note        VARCHAR(500) NULL,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (scenario_id, position),
  CONSTRAINT fk_prep_item FOREIGN KEY (scenario_id) REFERENCES scenario_preps(scenario_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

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
