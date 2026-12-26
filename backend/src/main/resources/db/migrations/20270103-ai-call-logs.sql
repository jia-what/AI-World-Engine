-- Every use of the model is written down with the account that asked, what for, and how much text it took.
-- Run in the current application database. Safe to run again.
SET @change = IF((SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'ai_call_logs' AND column_name = 'user_id') = 0,
  'ALTER TABLE ai_call_logs
     ADD COLUMN user_id BIGINT NULL AFTER id,
     ADD COLUMN kind VARCHAR(16) NOT NULL DEFAULT ''turn'' AFTER user_id,
     ADD COLUMN prompt_tokens INT NULL AFTER latency_ms,
     ADD COLUMN completion_tokens INT NULL AFTER prompt_tokens,
     MODIFY COLUMN instance_id BIGINT NULL AFTER kind,
     MODIFY COLUMN turn_id BIGINT NULL AFTER instance_id', 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;

-- Until now only conversations and their summaries were written down, always with their practice.
UPDATE ai_call_logs l JOIN learning_instances i ON i.id = l.instance_id SET l.user_id = i.user_id WHERE l.user_id IS NULL;
UPDATE ai_call_logs SET kind = 'feedback' WHERE provider = 'LearningFeedback';
UPDATE ai_call_logs SET provider = IF(provider = 'MockProposalProvider', 'mock', 'llm')
WHERE provider IN ('MockProposalProvider', 'LlmProposalProvider', 'LearningFeedback');

SET @change = IF((SELECT COUNT(*) FROM information_schema.table_constraints
  WHERE table_schema = DATABASE() AND table_name = 'ai_call_logs' AND constraint_name = 'fk_acl_user') = 0,
  'ALTER TABLE ai_call_logs
     MODIFY COLUMN user_id BIGINT NOT NULL,
     MODIFY COLUMN kind VARCHAR(16) NOT NULL,
     ADD KEY idx_acl_user_day (user_id, created_at),
     ADD CONSTRAINT fk_acl_user FOREIGN KEY (user_id) REFERENCES users(id)', 'DO 0');
PREPARE change_table FROM @change;
EXECUTE change_table;
DEALLOCATE PREPARE change_table;
