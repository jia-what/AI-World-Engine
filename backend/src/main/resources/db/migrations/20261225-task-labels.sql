-- Adds learner-facing task names to the two seeded scenarios. Run in the current application database.
-- Display text only: goals and completion rules of existing versions stay unchanged. Safe to run again.
-- An array keeps the display order; MySQL sorts the keys of a JSON object.
UPDATE scenario_versions sv JOIN scenarios s ON s.id = sv.scenario_id
SET sv.rules_json = JSON_SET(sv.rules_json, '$.taskLabels', JSON_ARRAY(
  JSON_OBJECT('key', 'greeted', 'label', '向前台说明来意'),
  JSON_OBJECT('key', 'providedName', 'label', '告知预订姓名'),
  JSON_OBJECT('key', 'providedId', 'label', '出示证件'),
  JSON_OBJECT('key', 'receivedKey', 'label', '领取房卡')))
WHERE s.code = 'hotel-check-in' AND sv.version_no = 1
  AND NOT JSON_CONTAINS_PATH(sv.rules_json, 'one', '$.taskLabels');

UPDATE scenario_versions sv JOIN scenarios s ON s.id = sv.scenario_id
SET sv.rules_json = JSON_SET(sv.rules_json, '$.taskLabels', JSON_ARRAY(
  JSON_OBJECT('key', 'greeted', 'label', '和服务员打招呼'),
  JSON_OBJECT('key', 'ordered', 'label', '点餐'),
  JSON_OBJECT('key', 'paid', 'label', '结账付款')))
WHERE s.code = 'restaurant-ordering' AND sv.version_no = 1
  AND NOT JSON_CONTAINS_PATH(sv.rules_json, 'one', '$.taskLabels');
