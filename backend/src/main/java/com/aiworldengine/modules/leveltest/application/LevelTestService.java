package com.aiworldengine.modules.leveltest.application;

import com.aiworldengine.modules.leveltest.infrastructure.LevelTestMapper;
import com.aiworldengine.modules.leveltest.infrastructure.LevelTestMapper.PathLink;
import com.aiworldengine.modules.leveltest.infrastructure.LevelTestMapper.ScenarioLink;
import com.aiworldengine.modules.leveltest.infrastructure.LevelTestMapper.StoredQuestion;
import com.aiworldengine.modules.leveltest.infrastructure.LevelTestMapper.StoredTest;
import com.aiworldengine.shared.error.BusinessException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A short placement test. Its result recommends where to start and never locks any content. */
@Service
public class LevelTestService {
    static final List<String> LEVELS = List.of("A1", "A2", "B1", "B2");
    static final int QUESTIONS_PER_LEVEL = 5;
    static final double PASS_RATE = 0.6;

    private final LevelTestMapper mapper;

    public LevelTestService(LevelTestMapper mapper) {
        this.mapper = mapper;
    }

    /** What a learner sees while answering. The correct answers stay on the server. */
    public record Question(int number, String prompt, List<String> options) {
    }

    public record Paper(long testId, List<Question> questions) {
    }

    public record Score(String level, int correct, int total, boolean passed) {
    }

    public record Reviewed(int number, String level, String prompt, List<String> options, int answer, Integer chosen,
                           String explanation) {
    }

    public record Result(long testId, String level, int correct, int total, LocalDateTime finishedAt,
                         List<Score> scores, List<Reviewed> questions, List<PathLink> paths,
                         List<ScenarioLink> scenarios) {
    }

    public record Overview(boolean unfinished, Result latest) {
    }

    public Overview overview(long user) {
        StoredTest latest = mapper.latest(user);
        return new Overview(mapper.unfinished(user) != null, latest == null ? null : result(latest));
    }

    /** Starts a test, or returns the one that was not handed in yet. */
    @Transactional
    public Paper start(long user) {
        mapper.lockUser(user);
        StoredTest unfinished = mapper.unfinished(user);
        long test = unfinished != null ? unfinished.id() : create(user);
        return new Paper(test, mapper.questions(test).stream()
                .map(row -> new Question(row.number(), row.prompt(), options(row))).toList());
    }

    private long create(long user) {
        Map<String, Object> row = new HashMap<>(Map.of("user", user));
        mapper.insertTest(row);
        long test = ((Number) row.get("id")).longValue();
        int position = 0;
        for (String level : LEVELS) {
            List<Long> drawn = mapper.draw(level, QUESTIONS_PER_LEVEL);
            if (drawn.size() < QUESTIONS_PER_LEVEL) {
                throw new BusinessException("LEVEL_TEST_UNAVAILABLE", "题库题目不足，暂时不能测试");
            }
            for (Long question : drawn) {
                mapper.addQuestion(test, ++position, question);
            }
        }
        return test;
    }

    /** @param answers one option index per question, in order; null means the question was left blank */
    @Transactional
    public Result submit(long user, long testId, List<Integer> answers) {
        StoredTest test = mapper.lock(testId);
        if (test == null || test.userId() != user) {
            throw new BusinessException("NOT_FOUND", "测试不存在");
        }
        if (test.finishedAt() != null) {
            // A repeated submission shows the stored result.
            return result(test);
        }
        List<StoredQuestion> questions = mapper.questions(testId);
        if (answers.size() != questions.size()
                || answers.stream().anyMatch(answer -> answer != null && (answer < 0 || answer > 3))) {
            throw new BusinessException("VALIDATION_ERROR", "答案数量或选项无效，请刷新后重新作答");
        }
        for (int i = 0; i < answers.size(); i++) {
            if (answers.get(i) != null) {
                mapper.answer(testId, questions.get(i).number(), answers.get(i));
            }
        }
        mapper.finish(testId, level(scores(mapper.questions(testId))));
        return result(mapper.lock(testId));
    }

    private Result result(StoredTest test) {
        List<StoredQuestion> questions = mapper.questions(test.id());
        List<Score> scores = scores(questions);
        return new Result(test.id(), test.resultLevel(), scores.stream().mapToInt(Score::correct).sum(),
                questions.size(), test.finishedAt(), scores,
                questions.stream().map(row -> new Reviewed(row.number(), row.level(), row.prompt(), options(row),
                        row.answerIndex(), row.chosenIndex(), row.explanation())).toList(),
                mapper.paths(test.resultLevel()), mapper.scenarios(test.resultLevel()));
    }

    private static List<Score> scores(List<StoredQuestion> questions) {
        List<Score> scores = new ArrayList<>();
        for (String level : LEVELS) {
            List<StoredQuestion> asked = questions.stream().filter(row -> row.level().equals(level)).toList();
            int correct = (int) asked.stream()
                    .filter(row -> Objects.equals(row.chosenIndex(), row.answerIndex())).count();
            scores.add(new Score(level, correct, asked.size(), !asked.isEmpty() && correct >= asked.size() * PASS_RATE));
        }
        return scores;
    }

    /** The highest level reached without failing a lower one, so lucky guesses on hard questions do not count. */
    static String level(List<Score> scores) {
        String reached = LEVELS.get(0);
        for (Score score : scores) {
            if (!score.passed()) {
                break;
            }
            reached = score.level();
        }
        return reached;
    }

    private static List<String> options(StoredQuestion row) {
        return List.of(row.optionA(), row.optionB(), row.optionC(), row.optionD());
    }
}
