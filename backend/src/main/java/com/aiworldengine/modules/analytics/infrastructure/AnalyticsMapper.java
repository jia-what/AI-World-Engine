package com.aiworldengine.modules.analytics.infrastructure;

import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** Read-only queries. Days come from the database clock, which has to run on the application's time zone. */
@Mapper
public interface AnalyticsMapper {
    record DayCount(LocalDate day, String kind, long total) {
    }

    record LearnerTotals(long completedPractices, long passedScenarios, long turns, long hints, long words,
                         long reviewCards, long masteredCards) {
    }

    record ReviewTotals(long reviews, long remembered) {
    }

    /** passedLevel: the highest difficulty it was passed at, null when it never was. */
    record ScenarioStats(long scenarioId, String title, String difficulty, long started, long completed,
                         long abandoned, long turns, long hints, String place, String passedLevel) {
    }

    record WeakItem(String type, String text, String detail, long forgotten, long reviews) {
    }

    /** studyDays counts every day with a conversation, a review or a correction. */
    record Today(long turns, int turnGoal, long reviews, int reviewGoal, long dueReviews, long studyDays) {
    }

    record SiteTotals(long users, long disabledUsers, long newUsers, long activeUsers, long publishedScenarios,
                      long draftScenarios, long practices, long completedPractices) {
    }

    record AiCalls(long total, long failed, Double averageLatencyMs) {
    }

    /** @param tokens what the model service reported, 0 in demo mode */
    record AiKind(String kind, long total, long failed, Double averageLatencyMs, long tokens) {
    }

    @Select("""
            SELECT CAST(created_at AS DATE) AS activity_day, 'turns' AS kind, COUNT(*) AS total
            FROM interaction_turns WHERE user_id = #{user} AND status = 'committed' AND created_at >= #{since}
            GROUP BY CAST(created_at AS DATE)
            UNION ALL
            SELECT review_date, 'reviews', COUNT(*) FROM review_logs
            WHERE user_id = #{user} AND review_date >= #{since} GROUP BY review_date
            UNION ALL
            SELECT CAST(created_at AS DATE), 'corrections', COUNT(*) FROM sentence_corrections
            WHERE user_id = #{user} AND created_at >= #{since} GROUP BY CAST(created_at AS DATE)
            """)
    List<DayCount> learnerDays(@Param("user") long user, @Param("since") LocalDate since);

    @Select("""
            SELECT
              (SELECT COUNT(*) FROM learning_instances
                WHERE user_id = #{user} AND lifecycle_status = 'completed') AS completed_practices,
              (SELECT COUNT(DISTINCT scenario_id) FROM learning_instances
                WHERE user_id = #{user} AND passed = TRUE) AS passed_scenarios,
              (SELECT COUNT(*) FROM interaction_turns WHERE user_id = #{user} AND status = 'committed') AS turns,
              (SELECT COUNT(*) FROM interaction_hints h JOIN learning_instances i ON i.id = h.instance_id
                WHERE i.user_id = #{user}) AS hints,
              (SELECT COUNT(*) FROM vocabulary_words WHERE user_id = #{user}) AS words,
              (SELECT COUNT(*) FROM review_cards WHERE user_id = #{user}) AS review_cards,
              (SELECT COUNT(*) FROM review_cards WHERE user_id = #{user} AND stability >= #{mastered}) AS mastered_cards
            """)
    LearnerTotals learnerTotals(@Param("user") long user, @Param("mastered") int masteredStability);

    @Select("""
            SELECT COUNT(*) AS reviews, COUNT(CASE WHEN rating <> 'again' THEN 1 END) AS remembered
            FROM review_logs WHERE user_id = #{user} AND review_date >= #{since}
            """)
    ReviewTotals reviews(@Param("user") long user, @Param("since") LocalDate since);

    @Select("""
            SELECT
              (SELECT COUNT(*) FROM interaction_turns
                WHERE user_id = #{user} AND status = 'committed' AND created_at >= #{today}) AS turns,
              u.daily_turns,
              (SELECT COUNT(*) FROM review_logs WHERE user_id = #{user} AND review_date = #{today}) AS reviews,
              u.daily_reviews,
              (SELECT COUNT(*) FROM review_cards WHERE user_id = #{user} AND due_date <= #{today}) AS due_reviews,
              (SELECT COUNT(*) FROM (
                 SELECT CAST(created_at AS DATE) AS study_day FROM interaction_turns
                   WHERE user_id = #{user} AND status = 'committed'
                 UNION SELECT review_date FROM review_logs WHERE user_id = #{user}
                 UNION SELECT CAST(created_at AS DATE) FROM sentence_corrections WHERE user_id = #{user}) d) AS study_days
            FROM users u WHERE u.id = #{user}
            """)
    Today today(@Param("user") long user, @Param("today") LocalDate today);

    /** @param user a learner, or null for all learners */
    @Select("""
            SELECT s.id, s.title, s.difficulty, COUNT(*) AS started,
                   COUNT(CASE WHEN i.lifecycle_status = 'completed' THEN 1 END) AS completed,
                   COUNT(CASE WHEN i.lifecycle_status = 'abandoned' THEN 1 END) AS abandoned,
                   COALESCE(SUM(t.turns), 0) AS turns, COALESCE(SUM(h.hints), 0) AS hints, s.place,
                   MAX(CASE WHEN i.passed = TRUE THEN i.level END) AS passed_level
            FROM learning_instances i JOIN scenarios s ON s.id = i.scenario_id
            LEFT JOIN (SELECT instance_id, COUNT(*) AS turns FROM interaction_turns
                       WHERE status = 'committed' GROUP BY instance_id) t ON t.instance_id = i.id
            LEFT JOIN (SELECT instance_id, COUNT(*) AS hints FROM interaction_hints
                       GROUP BY instance_id) h ON h.instance_id = i.id
            WHERE i.user_id = #{user,jdbcType=BIGINT} OR (#{user,jdbcType=BIGINT} IS NULL AND s.owner_id IS NULL
              AND i.user_id IN (SELECT id FROM users WHERE role = 'learner'))
            GROUP BY s.id, s.title, s.difficulty, s.place
            ORDER BY started DESC, s.id LIMIT 20
            """)
    List<ScenarioStats> scenarios(@Param("user") Long user);

    @Select("""
            SELECT c.item_type, COALESCE(w.word, s.corrected_text) AS item_text,
                   COALESCE(w.meaning, s.original_text) AS detail, c.lapse_count, c.review_count
            FROM review_cards c
            LEFT JOIN sentence_corrections s ON c.item_type = 'correction' AND s.id = c.item_id
            LEFT JOIN vocabulary_words w ON c.item_type = 'word' AND w.id = c.item_id
            WHERE c.user_id = #{user} AND c.lapse_count > 0
            ORDER BY c.lapse_count DESC, c.id DESC LIMIT 10
            """)
    List<WeakItem> weakItems(long user);

    /** original, corrected: the latest sentence of this kind, so that the name of the mistake says something. */
    record MistakeKind(String type, long total, String original, String corrected) {
    }

    @Select("""
            SELECT c.error_type, m.total, c.original_text, c.corrected_text FROM sentence_corrections c
            JOIN (SELECT MAX(id) AS id, COUNT(*) AS total FROM sentence_corrections
                  WHERE user_id = #{user} AND error_type IS NOT NULL GROUP BY error_type) m ON m.id = c.id
            ORDER BY m.total DESC, c.id DESC
            """)
    List<MistakeKind> mistakes(long user);

    /** Only learners count. What administrators try out would distort the picture; only their use of the AI is included. */
    String ACTIVE = """
            (SELECT user_id, CAST(created_at AS DATE) AS activity_day FROM interaction_turns
               WHERE status = 'committed' AND created_at >= #{since}
             UNION SELECT user_id, review_date FROM review_logs WHERE review_date >= #{since}
             UNION SELECT user_id, CAST(created_at AS DATE) FROM sentence_corrections WHERE created_at >= #{since}) a
            JOIN users learner ON learner.id = a.user_id AND learner.role = 'learner'
            """;

    @Select("""
            SELECT
              (SELECT COUNT(*) FROM users WHERE role = 'learner') AS users,
              (SELECT COUNT(*) FROM users WHERE role = 'learner' AND status <> 'active') AS disabled_users,
              (SELECT COUNT(*) FROM users WHERE role = 'learner' AND created_at >= #{since}) AS new_users,
              (SELECT COUNT(DISTINCT a.user_id) FROM
            """ + ACTIVE + """
              ) AS active_users,
              (SELECT COUNT(*) FROM scenarios WHERE publish_status = 'published' AND owner_id IS NULL) AS published_scenarios,
              (SELECT COUNT(*) FROM scenarios WHERE publish_status = 'draft' AND owner_id IS NULL) AS draft_scenarios,
              (SELECT COUNT(*) FROM learning_instances WHERE user_id IN (SELECT id FROM users WHERE role = 'learner')) AS practices,
              (SELECT COUNT(*) FROM learning_instances WHERE lifecycle_status = 'completed'
                AND user_id IN (SELECT id FROM users WHERE role = 'learner')) AS completed_practices
            """)
    SiteTotals siteTotals(@Param("since") LocalDate since);

    @Select("""
            SELECT a.activity_day, 'activeUsers' AS kind, COUNT(DISTINCT a.user_id) AS total FROM
            """ + ACTIVE + """
            GROUP BY a.activity_day
            UNION ALL
            SELECT CAST(started_at AS DATE), 'started', COUNT(*) FROM learning_instances
            WHERE started_at >= #{since} AND user_id IN (SELECT id FROM users WHERE role = 'learner')
            GROUP BY CAST(started_at AS DATE)
            UNION ALL
            SELECT CAST(created_at AS DATE), 'aiCalls', COUNT(*) FROM ai_call_logs
            WHERE created_at >= #{since} GROUP BY CAST(created_at AS DATE)
            """)
    List<DayCount> siteDays(@Param("since") LocalDate since);

    @Select("""
            SELECT COUNT(*) AS total, COUNT(CASE WHEN status <> 'success' THEN 1 END) AS failed,
                   AVG(latency_ms) AS average_latency
            FROM ai_call_logs WHERE created_at >= #{since}
            """)
    AiCalls aiCalls(@Param("since") LocalDate since);

    @Select("""
            SELECT kind, COUNT(*) AS total, COUNT(CASE WHEN status <> 'success' THEN 1 END) AS failed,
                   AVG(latency_ms) AS average_latency,
                   COALESCE(SUM(COALESCE(prompt_tokens, 0) + COALESCE(completion_tokens, 0)), 0) AS tokens
            FROM ai_call_logs WHERE created_at >= #{since} GROUP BY kind ORDER BY total DESC, kind
            """)
    List<AiKind> aiKinds(@Param("since") LocalDate since);
}
