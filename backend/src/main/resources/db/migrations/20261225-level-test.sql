-- Run in the current application database. Safe to run again.
-- Level test: a question bank, the tests taken, and the answers of each test.
CREATE TABLE IF NOT EXISTS level_questions (
  id           BIGINT PRIMARY KEY AUTO_INCREMENT,
  code         VARCHAR(16)  NOT NULL UNIQUE,
  level        VARCHAR(2)   NOT NULL,
  prompt       VARCHAR(300) NOT NULL,
  option_a     VARCHAR(100) NOT NULL,
  option_b     VARCHAR(100) NOT NULL,
  option_c     VARCHAR(100) NOT NULL,
  option_d     VARCHAR(100) NOT NULL,
  answer_index TINYINT      NOT NULL,
  explanation  VARCHAR(300) NOT NULL,
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_question_level (level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS level_tests (
  id           BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id      BIGINT     NOT NULL,
  result_level VARCHAR(2) NULL,
  created_at   DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished_at  DATETIME   NULL,
  KEY idx_level_test_user (user_id, id),
  CONSTRAINT fk_level_test_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- chosen_index stays NULL when the question was left blank.
CREATE TABLE IF NOT EXISTS level_test_answers (
  test_id      BIGINT  NOT NULL,
  position     INT     NOT NULL,
  question_id  BIGINT  NOT NULL,
  chosen_index TINYINT NULL,
  PRIMARY KEY (test_id, position),
  UNIQUE KEY uk_level_test_question (test_id, question_id),
  CONSTRAINT fk_level_answer_test FOREIGN KEY (test_id) REFERENCES level_tests(id),
  CONSTRAINT fk_level_answer_question FOREIGN KEY (question_id) REFERENCES level_questions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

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
