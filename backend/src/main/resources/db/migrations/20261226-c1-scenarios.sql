-- Run in the current application database after the migrations of 20261225. Safe to run again.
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
