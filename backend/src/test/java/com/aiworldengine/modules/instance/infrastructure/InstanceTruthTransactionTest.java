package com.aiworldengine.modules.instance.infrastructure;

import com.aiworldengine.modules.runtime.domain.port.InstanceTruthRepository;
import com.aiworldengine.shared.error.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/** Defaults to H2. TEST_MYSQL_SERVER enables isolated MySQL schemas, never the learning database. */
class InstanceTruthTransactionTest {
    private JdbcTemplate jdbc;
    private InstanceTruthRepository repository;
    private LearningInstanceMapper instances;
    private CommittedEventMapper events;
    private TransactionTemplate transaction;
    private JdbcTemplate mysqlAdmin;
    private String testSchema;
    private SqlSessionTemplate session;

    @BeforeEach
    void setUp() throws Exception {
        DriverManagerDataSource ds;
        String server = System.getenv("TEST_MYSQL_SERVER");
        if (server == null || server.isBlank()) {
            ds = new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID()
                    + ";MODE=MySQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=5000", "sa", "");
        } else {
            // Accept a server address only: a caller cannot point these destructive fixtures at an existing schema.
            if (!server.matches("jdbc:mysql://[a-zA-Z0-9.\\-]+:[0-9]+")) {
                throw new IllegalArgumentException("TEST_MYSQL_SERVER must contain only jdbc:mysql://host:port");
            }
            String user = System.getenv("TEST_MYSQL_USER");
            String password = System.getenv("TEST_MYSQL_PASSWORD");
            String options = "?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC";
            mysqlAdmin = new JdbcTemplate(new DriverManagerDataSource(server + "/" + options, user, password));
            testSchema = "awe_test_" + UUID.randomUUID().toString().replace("-", "");
            mysqlAdmin.execute("CREATE DATABASE " + testSchema);
            ds = new DriverManagerDataSource(server + "/" + testSchema + options, user, password);
        }
        jdbc = new JdbcTemplate(ds);
        jdbc.execute("CREATE TABLE learning_instances(id BIGINT PRIMARY KEY, user_id BIGINT, "
                + "scenario_version_id BIGINT, lifecycle_status VARCHAR(32), completed_at TIMESTAMP, last_interacted_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE instance_states(instance_id BIGINT PRIMARY KEY, state_version INT, "
                + "task_progress_json JSON, facts_json JSON, completion_status VARCHAR(32))");
        jdbc.execute("CREATE TABLE committed_events(id BIGINT AUTO_INCREMENT PRIMARY KEY, instance_id BIGINT, "
                + "turn_id BIGINT, sequence_no INT, event_type VARCHAR(64), input_text TEXT, presentation_text TEXT NOT NULL, "
                + "accepted_effects_json JSON, state_version_after INT, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, UNIQUE(instance_id, sequence_no))");
        jdbc.execute("CREATE TABLE interaction_turns(id BIGINT PRIMARY KEY, status VARCHAR(32), committed_event_id BIGINT, "
                + "finished_at TIMESTAMP, failure_code VARCHAR(64), failure_message TEXT)");
        jdbc.update("INSERT INTO learning_instances(id,user_id,scenario_version_id,lifecycle_status) VALUES(1,7,1,'active')");
        jdbc.update("INSERT INTO instance_states VALUES(1,0,'{}','{}','ready_to_complete')");
        jdbc.update("INSERT INTO interaction_turns(id,status) VALUES(10,'processing')");
        var config = new org.apache.ibatis.session.Configuration();
        config.addMapper(LearningInstanceMapper.class);
        config.addMapper(InstanceStateMapper.class);
        config.addMapper(CommittedEventMapper.class);
        config.addMapper(InteractionTurnMapper.class);
        config.addMapper(AiCallLogMapper.class);
        var factory = new SqlSessionFactoryBean();
        factory.setDataSource(ds);
        factory.setConfiguration(config);
        session = new SqlSessionTemplate(factory.getObject());
        instances = session.getMapper(LearningInstanceMapper.class);
        events = session.getMapper(CommittedEventMapper.class);
        var target = new MyBatisInstanceTruthRepository(session.getMapper(InstanceStateMapper.class),
                session.getMapper(CommittedEventMapper.class), session.getMapper(InteractionTurnMapper.class), instances);
        var manager = new DataSourceTransactionManager(ds);
        transaction = new TransactionTemplate(manager);
        var proxy = new ProxyFactory(target);
        proxy.addAdvice(new TransactionInterceptor(manager, new AnnotationTransactionAttributeSource()));
        repository = (InstanceTruthRepository) proxy.getProxy();
    }

    @AfterEach
    void cleanUp() {
        if (mysqlAdmin != null && testSchema != null && testSchema.matches("awe_test_[0-9a-f]{32}")) {
            mysqlAdmin.execute("DROP DATABASE " + testSchema);
        }
    }

    private InstanceTruthRepository.CompletionCommand completion(int version) {
        return new InstanceTruthRepository.CompletionCommand(1L, version, "{}", "{}", "{\"completionStatus\":\"completed\"}");
    }

    private InstanceTruthRepository.CommitCommand turn() {
        return new InstanceTruthRepository.CommitCommand(1L, 10L, 0, 1, "{}", "{}",
                "ready_to_complete", "TURN_COMMITTED", "Thanks", "Welcome", "{}");
    }

    private void assertTruth(String lifecycle, String status, int version, int events) {
        assertEquals(lifecycle, jdbc.queryForObject("SELECT lifecycle_status FROM learning_instances", String.class));
        assertEquals(status, jdbc.queryForObject("SELECT completion_status FROM instance_states", String.class));
        assertEquals(version, jdbc.queryForObject("SELECT state_version FROM instance_states", Integer.class));
        assertEquals(events, jdbc.queryForObject("SELECT COUNT(*) FROM committed_events", Integer.class));
    }

    @Test
    void completionCommitsOneEventAndVersionWithoutInventingATurn() {
        var result = repository.complete(completion(0));
        assertTruth("completed", "completed", 1, 1);
        assertEquals(1, result.stateVersion());
        assertEquals("INSTANCE_COMPLETED", jdbc.queryForObject("SELECT event_type FROM committed_events", String.class));
        assertNull(jdbc.queryForObject("SELECT turn_id FROM committed_events", Long.class));
        assertNotNull(jdbc.queryForObject("SELECT completed_at FROM learning_instances", java.sql.Timestamp.class));
        assertEquals("processing", jdbc.queryForObject("SELECT status FROM interaction_turns", String.class));
        assertThrows(BusinessException.class, () -> repository.complete(completion(1)));
        assertTruth("completed", "completed", 1, 1);
    }

    @Test
    void eventInsertFailureRollsBackSnapshot() {
        jdbc.execute("ALTER TABLE committed_events ADD CONSTRAINT fail_event CHECK(event_type <> 'INSTANCE_COMPLETED')");
        assertThrows(RuntimeException.class, () -> repository.complete(completion(0)));
        assertTruth("active", "ready_to_complete", 0, 0);
    }

    @Test
    void lifecycleWriteFailureRollsBackEventAndSnapshot() {
        jdbc.execute("ALTER TABLE learning_instances ADD CONSTRAINT fail_completion CHECK(lifecycle_status <> 'completed')");
        assertThrows(RuntimeException.class, () -> repository.complete(completion(0)));
        assertTruth("active", "ready_to_complete", 0, 0);
    }

    @Test
    void staleVersionCannotPartiallyComplete() {
        assertThrows(BusinessException.class, () -> repository.complete(completion(9)));
        assertTruth("active", "ready_to_complete", 0, 0);
    }

    @Test
    void missingTurnRollsBackSnapshotAndEvent() {
        jdbc.update("DELETE FROM interaction_turns");
        assertThrows(BusinessException.class, () -> repository.commit(turn()));
        assertTruth("active", "ready_to_complete", 0, 0);
    }

    @Test
    void inFlightTurnCannotCommitAfterCompletionWinsLock() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<?> loser = transaction.execute(status -> {
                instances.lockById(1L);
                CountDownLatch started = new CountDownLatch(1);
                Future<?> future = executor.submit(() -> {
                    started.countDown();
                    return repository.commit(turn());
                });
                assertDoesNotThrow(() -> assertTrue(started.await(5, TimeUnit.SECONDS)));
                assertThrows(TimeoutException.class, () -> future.get(150, TimeUnit.MILLISECONDS));
                repository.complete(completion(0));
                return future;
            });
            ExecutionException error = assertThrows(ExecutionException.class, () -> loser.get(5, TimeUnit.SECONDS));
            assertInstanceOf(BusinessException.class, error.getCause());
            assertTruth("completed", "completed", 1, 1);
            assertEquals("processing", jdbc.queryForObject("SELECT status FROM interaction_turns", String.class));
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void turnWinningLockMakesStaleCompletionFailThenFreshCompletionSucceeds() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<?> loser = transaction.execute(status -> {
                instances.lockById(1L);
                CountDownLatch started = new CountDownLatch(1);
                Future<?> future = executor.submit(() -> {
                    started.countDown();
                    return repository.complete(completion(0));
                });
                assertDoesNotThrow(() -> assertTrue(started.await(5, TimeUnit.SECONDS)));
                assertThrows(TimeoutException.class, () -> future.get(150, TimeUnit.MILLISECONDS));
                repository.commit(turn());
                return future;
            });
            ExecutionException error = assertThrows(ExecutionException.class, () -> loser.get(5, TimeUnit.SECONDS));
            assertInstanceOf(BusinessException.class, error.getCause());
            assertTruth("active", "ready_to_complete", 1, 1);
            repository.complete(completion(1));
            assertTruth("completed", "completed", 2, 2);
            assertEquals("committed", jdbc.queryForObject("SELECT status FROM interaction_turns", String.class));
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void pausedInstanceRejectsTurnButCanComplete() {
        jdbc.update("UPDATE learning_instances SET lifecycle_status='paused'");
        assertThrows(BusinessException.class, () -> repository.commit(turn()));
        repository.complete(completion(0));
        assertTruth("completed", "completed", 1, 1);
    }

    private void longHistory() {
        for (int i = 0; i <= 252; i++) {
            String type = i == 0 ? "OPENING" : i == 252 ? "INSTANCE_COMPLETED" : "TURN_COMMITTED";
            jdbc.update("INSERT INTO committed_events(instance_id,sequence_no,event_type,input_text,presentation_text,"
                    + "accepted_effects_json,state_version_after) VALUES(1,?,?,?,?,'{}',?)",
                    i, type, "input-" + i, "reply-" + i, i);
        }
    }

    @Test
    void recentContextUsesLastTenDialogueEventsInChronologicalOrder() {
        longHistory();
        var recent = events.recentDialogue(1L, 10);
        assertEquals(10, recent.size());
        assertEquals(242, recent.get(0).getSequenceNo());
        assertEquals(251, recent.get(9).getSequenceNo());
        assertEquals("input-251", recent.get(9).getInputText());
        assertTrue(recent.stream().allMatch(e -> "TURN_COMMITTED".equals(e.getEventType())));
    }

    @Test
    void historyCursorTraversesAllEventsWithoutDuplicatesEvenIfNewEventArrives() {
        longHistory();
        var page = events.historyPage(1L, null, 50);
        assertEquals(203, page.items().get(0).getSequenceNo());
        assertEquals(252, page.items().get(49).getSequenceNo());
        jdbc.update("INSERT INTO committed_events(instance_id,sequence_no,event_type,presentation_text,accepted_effects_json) "
                + "VALUES(1,253,'TURN_COMMITTED','new reply','{}')");
        var sequences = new ArrayList<Integer>();
        while (true) {
            for (int i = 1; i < page.items().size(); i++) {
                assertTrue(page.items().get(i - 1).getSequenceNo() < page.items().get(i).getSequenceNo());
            }
            page.items().forEach(event -> sequences.add(event.getSequenceNo()));
            if (!page.hasMore()) break;
            page = events.historyPage(1L, page.nextBeforeSequenceNo(), 50);
        }
        assertEquals(253, sequences.size());
        assertEquals(253, new HashSet<>(sequences).size());
        assertTrue(sequences.contains(0));
        assertFalse(sequences.contains(253));
        assertNull(page.nextBeforeSequenceNo());
    }

    @Test
    void feedbackAndEpilogueSourcesAreNotTruncatedAtTwoHundredOrIncludeCompletion() {
        longHistory();
        var dialogue = events.allDialogue(1L);
        assertEquals(252, dialogue.size());
        assertEquals("input-251", dialogue.get(251).getInputText());
        assertEquals(251, events.allTurnEffects(1L).size());
        assertFalse(dialogue.stream().anyMatch(e -> "INSTANCE_COMPLETED".equals(e.getEventType())));
    }

    @Test
    void historyEmptyAndExactPageBoundariesAreUnambiguous() {
        assertFalse(events.historyPage(1L, null, 50).hasMore());
        longHistory();
        var page = events.historyPage(1L, 50, 50);
        assertEquals(50, page.items().size());
        assertEquals(0, page.items().get(0).getSequenceNo());
        assertFalse(page.hasMore());
        assertNull(page.nextBeforeSequenceNo());
        assertTrue(events.historyPage(1L, 0, 50).items().isEmpty());
        assertTrue(events.historyPage(2L, null, 50).items().isEmpty());
    }

    @Test
    @org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(named="TEST_MYSQL_SERVER", matches=".+")
    void b3RuntimeRejectsBadProposalsWithoutChangingMysqlTruthAndCanContinue() {
        jdbc.execute("ALTER TABLE learning_instances ADD scenario_id BIGINT DEFAULT 1, "
                + "ADD started_at TIMESTAMP NULL, ADD abandoned_at TIMESTAMP NULL");
        jdbc.execute("ALTER TABLE interaction_turns MODIFY id BIGINT AUTO_INCREMENT, "
                + "ADD instance_id BIGINT, ADD user_id BIGINT, ADD client_turn_key VARCHAR(128), "
                + "ADD input_text TEXT, ADD created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                + "ADD UNIQUE(instance_id,client_turn_key)");
        jdbc.execute("CREATE TABLE ai_call_logs(id BIGINT AUTO_INCREMENT PRIMARY KEY, turn_id BIGINT, "
                + "instance_id BIGINT, provider VARCHAR(255), status VARCHAR(32), latency_ms INT, error_summary TEXT)");
        jdbc.update("UPDATE instance_states SET completion_status='in_progress', "
                + "task_progress_json=JSON_OBJECT('greeted',true,'providedName',false), "
                + "facts_json=JSON_OBJECT('location','front_desk','reservationName',NULL)");
        var json = new com.aiworldengine.shared.json.JsonSupport(new com.fasterxml.jackson.databind.ObjectMapper());
        var scenarios = org.mockito.Mockito.mock(com.aiworldengine.modules.scenario.infrastructure.ScenarioMapper.class);
        org.mockito.Mockito.when(scenarios.findVersionBundle(1L)).thenReturn(java.util.Map.of(
                "rulesJson", "{}", "completionRulesJson", "{\"requiredFlags\":[\"providedName\"]}"));
        var pending = new java.util.concurrent.atomic.AtomicReference<com.aiworldengine.modules.runtime.domain.model.Proposal>();
        com.aiworldengine.modules.runtime.domain.port.ProposalProvider provider = context -> pending.get();
        var runtime = new com.aiworldengine.modules.runtime.domain.WorldRuntime(instances,
                session.getMapper(InstanceStateMapper.class), session.getMapper(InteractionTurnMapper.class), events,
                scenarios, provider, new com.aiworldengine.modules.runtime.domain.ProposalValidator(json), repository,
                session.getMapper(AiCallLogMapper.class), json);
        // Compare JSON as text, not driver-specific byte[] identity.
        String beforeJson = jdbc.queryForObject("SELECT CONCAT(CAST(task_progress_json AS CHAR),CAST(facts_json AS CHAR)) FROM instance_states", String.class);
        var bad = java.util.List.of(
                new com.aiworldengine.modules.runtime.domain.model.Proposal("Hi", "{\"taskProgress\":{\"unknown\":true}}", "[]"),
                new com.aiworldengine.modules.runtime.domain.model.Proposal("Hi", "{\"taskProgress\":{\"providedName\":1}}", "[]"),
                new com.aiworldengine.modules.runtime.domain.model.Proposal("Hi", "{\"taskProgress\":{\"greeted\":false}}", "[]"),
                new com.aiworldengine.modules.runtime.domain.model.Proposal("Hi", "{\"facts\":{\"location\":\"airport\"}}", "[]"),
                new com.aiworldengine.modules.runtime.domain.model.Proposal("Hi", "{\"facts\":{\"room\":405}}", "[]"),
                new com.aiworldengine.modules.runtime.domain.model.Proposal("Hi", "{\"facts\":{\"reservationName\":42}}", "[]"),
                new com.aiworldengine.modules.runtime.domain.model.Proposal("Hi", "{", "[]"),
                new com.aiworldengine.modules.runtime.domain.model.Proposal("Hi", "{\"taskProgress\":{\"providedName\":true}}", "{}"));
        for (int i = 0; i < bad.size(); i++) {
            pending.set(bad.get(i));
            String key = "b3-" + i;
            var error = assertThrows(BusinessException.class, () -> runtime.handleTurn(
                    new com.aiworldengine.modules.runtime.domain.model.TurnCommand(1L, 7L, key, "My name is Alice.")));
            assertEquals("PROPOSAL_REJECTED", error.getCode());
            assertTruth("active", "in_progress", 0, 0);
            assertEquals(beforeJson, jdbc.queryForObject("SELECT CONCAT(CAST(task_progress_json AS CHAR),CAST(facts_json AS CHAR)) FROM instance_states", String.class));
            assertEquals("failed", jdbc.queryForObject("SELECT status FROM interaction_turns WHERE client_turn_key=?", String.class, key));
            assertEquals("PROPOSAL_REJECTED", jdbc.queryForObject("SELECT failure_code FROM interaction_turns WHERE client_turn_key=?", String.class, key));
        }
        pending.set(new com.aiworldengine.modules.runtime.domain.model.Proposal("Welcome Alice",
                "{\"taskProgress\":{\"providedName\":true},\"facts\":{\"reservationName\":\"Alice\"}}",
                "[{\"original\":\"My name is Alice.\",\"suggestion\":\"My reservation is under Alice.\"}]"));
        var result = runtime.handleTurn(new com.aiworldengine.modules.runtime.domain.model.TurnCommand(1L, 7L, "b3-valid", "My name is Alice."));
        assertTruth("active", "ready_to_complete", 1, 1);
        assertEquals(1, json.toList(result.lightweightHintsJson()).size());
        assertEquals("committed", jdbc.queryForObject("SELECT status FROM interaction_turns WHERE client_turn_key='b3-valid'", String.class));
    }
}
