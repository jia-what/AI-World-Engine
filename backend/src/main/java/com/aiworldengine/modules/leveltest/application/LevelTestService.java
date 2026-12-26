package com.aiworldengine.modules.leveltest.application;

import com.aiworldengine.modules.leveltest.infrastructure.LevelTestMapper;
import com.aiworldengine.modules.leveltest.infrastructure.LevelTestMapper.Stock;
import com.aiworldengine.modules.leveltest.infrastructure.LevelTestMapper.StoredQuestion;
import com.aiworldengine.modules.leveltest.infrastructure.LevelTestMapper.StoredTest;
import com.aiworldengine.shared.error.BusinessException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A placement test in three stages. The first one asks for the use of English at every level and gives a rough
 * estimate. The other two hold short texts and dialogues of one level each, and follow the learner up or down.
 * C1 is the highest level and stands for everything from there on.
 * The result recommends where to start and never locks any content.
 */
@Service
public class LevelTestService {
    static final List<String> LEVELS = List.of("A1", "A2", "B1", "B2", "C1");
    static final int STAGES = 3;
    static final int FIRST_STAGE_PER_LEVEL = 2;
    /** Correct answers in the first stage that are needed to go on at A2, B1, B2 and C1. */
    static final List<Integer> ESTIMATE = List.of(4, 6, 8, 9);
    static final double MOVE_UP = 0.75;
    static final double MOVE_DOWN = 0.5;
    static final double PASS = 0.65;
    /** Texts of each kind in the second and in the third stage. */
    private static final Map<String, Integer> TEXTS = Map.of("notice", 1, "cloze", 1, "dialogue", 2);
    private static final List<String> ORDER = List.of("notice", "cloze", "dialogue");
    private static final String LISTENING = "dialogue";

    private final LevelTestMapper mapper;

    public LevelTestService(LevelTestMapper mapper) {
        this.mapper = mapper;
    }

    /** What a learner sees while answering. The correct answers stay on the server. */
    public record Question(int number, String prompt, List<String> options) {
    }

    /** Questions that belong together, with the text they are about. */
    public record Part<T>(String kind, String level, String body, List<T> questions) {
    }

    public record Paper(long testId, int stage, List<Part<Question>> parts) {
    }

    /** A question left blank keeps its answer and explanation to itself: both are null. */
    public record Reviewed(int number, String prompt, List<String> options, Integer answer, Integer chosen,
                           String explanation) {
    }

    public record Score(String name, int correct, int total) {
    }

    /** level is null for the first stage, which mixes all levels. */
    public record StageScore(int stage, String level, int correct, int total) {
    }

    public record Result(long testId, String level, int correct, int total, LocalDateTime finishedAt, boolean listening,
                         List<Score> skills, List<StageScore> stages, List<Part<Reviewed>> parts) {
    }

    public record Overview(boolean unfinished, Result latest) {
    }

    /** Either the next questions or the result. */
    public record Step(Paper paper, Result result) {
    }

    public Overview overview(long user) {
        StoredTest latest = mapper.latest(user);
        return new Overview(mapper.unfinished(user) != null, latest == null ? null : result(latest));
    }

    /** Starts a test, or returns the current stage of the one that is not finished yet. */
    @Transactional
    public Paper start(long user) {
        mapper.lockUser(user);
        StoredTest unfinished = mapper.unfinished(user);
        return unfinished != null ? paper(unfinished.id(), unfinished.stage()) : paper(create(user), 1);
    }

    /** Gives up the test that is not finished yet, if there is one. Earlier results stay. */
    @Transactional
    public void abandon(long user) {
        mapper.lockUser(user);
        StoredTest unfinished = mapper.unfinished(user);
        // Its last stage may have been handed in at the same moment.
        if (unfinished != null && mapper.lock(unfinished.id()).finishedAt() == null) {
            mapper.deleteAnswers(unfinished.id());
            mapper.deleteTest(unfinished.id());
        }
    }

    /** How many of a kind each level needs at least, so that no test runs out of them. */
    static int needed(String kind) {
        return TEXTS.containsKey(kind) ? TEXTS.get(kind) * (STAGES - 1) : FIRST_STAGE_PER_LEVEL;
    }

    private long create(long user) {
        // Checked for all levels at once, so nobody gets stuck half way.
        Map<String, Integer> stock = mapper.stock().stream()
                .collect(Collectors.toMap(row -> row.level() + row.kind(), Stock::amount));
        for (String level : LEVELS) {
            boolean enough = Stream.concat(Stream.of("use"), ORDER.stream())
                    .allMatch(kind -> stock.getOrDefault(level + kind, 0) >= needed(kind));
            if (!enough) {
                throw new BusinessException("LEVEL_TEST_UNAVAILABLE", "题库题目不足，暂时不能测试");
            }
        }
        Map<String, Object> row = new HashMap<>(Map.of("user", user));
        mapper.insertTest(row);
        long test = ((Number) row.get("id")).longValue();
        int position = 0;
        for (String level : LEVELS) {
            for (Long question : mapper.drawQuestions(user, level, FIRST_STAGE_PER_LEVEL)) {
                mapper.addQuestion(test, ++position, 1, question);
            }
        }
        return test;
    }

    private void addTexts(StoredTest test, int stage, String level, int position, boolean listening) {
        for (String kind : ORDER) {
            if (kind.equals(LISTENING) && !listening) {
                continue;
            }
            for (Long text : mapper.drawPassages(test.userId(), test.id(), level, kind, TEXTS.get(kind))) {
                for (Long question : mapper.questionsAbout(text)) {
                    mapper.addQuestion(test.id(), ++position, stage, question);
                }
            }
        }
    }

    /**
     * Hands in one stage.
     *
     * @param answers one option index per question of the stage, in order; null means the question was left blank
     * @param listening false when the learner cannot hear the dialogues; those of this stage then do not count
     */
    @Transactional
    public Step submit(long user, long testId, int stage, List<Integer> answers, boolean listening) {
        StoredTest test = mapper.lock(testId);
        if (test == null || test.userId() != user) {
            throw new BusinessException("NOT_FOUND", "测试不存在");
        }
        if (test.finishedAt() != null) {
            return new Step(null, result(test));
        }
        if (stage < test.stage()) {
            // This stage was handed in before, for example when the answer got lost on the way.
            return new Step(paper(testId, test.stage()), null);
        }
        List<StoredQuestion> asked = stage(mapper.questions(testId), stage);
        if (stage != test.stage() || answers.size() != asked.size()) {
            throw new BusinessException("VALIDATION_ERROR", "答案数量无效，请刷新后重新作答");
        }
        for (int i = 0; i < asked.size(); i++) {
            StoredQuestion question = asked.get(i);
            Integer answer = answers.get(i);
            if (answer != null && (answer < 0 || answer >= options(question).size())) {
                throw new BusinessException("VALIDATION_ERROR", "选项无效，请刷新后重新作答");
            }
            if (!listening && question.kind().equals(LISTENING)) {
                mapper.removeQuestion(testId, question.number());
            } else if (answer != null) {
                mapper.answer(testId, question.number(), answer);
            }
        }
        boolean hears = listening && test.listening();
        if (!hears && test.listening()) {
            mapper.skipListening(testId);
        }
        List<StoredQuestion> all = mapper.questions(testId);
        if (stage == STAGES) {
            mapper.finish(testId, level(stages(all)));
            return new Step(null, result(mapper.lock(testId)));
        }
        StageScore score = score(stage(all, stage), stage);
        addTexts(test, stage + 1, stage == 1 ? estimate(score.correct()) : next(score),
                asked.get(asked.size() - 1).number(), hears);
        mapper.moveOn(testId, stage + 1);
        return new Step(paper(testId, stage + 1), null);
    }

    static String estimate(int correct) {
        return LEVELS.get((int) ESTIMATE.stream().filter(needed -> correct >= needed).count());
    }

    /** One level up after a good stage, one down after a poor one, otherwise more questions of the same level. */
    static String next(StageScore score) {
        double rate = (double) score.correct() / score.total();
        int step = rate >= MOVE_UP ? 1 : rate < MOVE_DOWN ? -1 : 0;
        return LEVELS.get(Math.min(LEVELS.size() - 1, Math.max(0, LEVELS.indexOf(score.level()) + step)));
    }

    /**
     * The highest level passed in the stages after the first one. Two stages of the same level count together.
     * Whoever passes none of them is placed just below the easiest one.
     */
    static String level(List<StageScore> stages) {
        int lowest = LEVELS.size() - 1;
        for (int i = LEVELS.size() - 1; i >= 0; i--) {
            String level = LEVELS.get(i);
            List<StageScore> tried = stages.stream().filter(stage -> level.equals(stage.level())).toList();
            if (tried.isEmpty()) {
                continue;
            }
            lowest = i;
            int total = tried.stream().mapToInt(StageScore::total).sum();
            if (tried.stream().mapToInt(StageScore::correct).sum() >= total * PASS) {
                return level;
            }
        }
        return LEVELS.get(Math.max(0, lowest - 1));
    }

    private Paper paper(long test, int stage) {
        return new Paper(test, stage, parts(stage(mapper.questions(test), stage), stage > 1,
                row -> new Question(row.number(), row.prompt(), options(row))));
    }

    private Result result(StoredTest test) {
        List<StoredQuestion> questions = mapper.questions(test.id());
        return new Result(test.id(), test.resultLevel(), correct(questions), questions.size(), test.finishedAt(),
                test.listening(), skills(questions), stages(questions),
                parts(questions, true, row -> new Reviewed(row.number(), row.prompt(), options(row),
                        row.chosenIndex() == null ? null : Integer.valueOf(row.answerIndex()), row.chosenIndex(),
                        row.chosenIndex() == null ? null : row.explanation())));
    }

    /** Neighbouring questions about the same text form one part, and so do those without a text. */
    private static <T> List<Part<T>> parts(List<StoredQuestion> rows, boolean withLevel, Function<StoredQuestion, T> view) {
        List<Part<T>> parts = new ArrayList<>();
        StoredQuestion before = null;
        for (StoredQuestion row : rows) {
            boolean together = before != null && Objects.equals(before.passageId(), row.passageId())
                    && (row.passageId() != null || !withLevel || before.level().equals(row.level()));
            if (!together) {
                parts.add(new Part<>(row.kind(), withLevel ? row.level() : null, row.body(), new ArrayList<>()));
            }
            parts.get(parts.size() - 1).questions().add(view.apply(row));
            before = row;
        }
        return parts;
    }

    private static List<Score> skills(List<StoredQuestion> questions) {
        Map<String, List<StoredQuestion>> bySkill = questions.stream().collect(Collectors.groupingBy(row ->
                switch (row.kind()) {
                    case "use" -> "use";
                    case LISTENING -> "listening";
                    default -> "reading";
                }));
        return Stream.of("use", "reading", "listening").filter(bySkill::containsKey)
                .map(skill -> new Score(skill, correct(bySkill.get(skill)), bySkill.get(skill).size())).toList();
    }

    private static List<StageScore> stages(List<StoredQuestion> questions) {
        return questions.stream().map(StoredQuestion::stage).distinct()
                .map(stage -> score(stage(questions, stage), stage)).toList();
    }

    private static StageScore score(List<StoredQuestion> asked, int stage) {
        return new StageScore(stage, stage > 1 ? asked.get(0).level() : null, correct(asked), asked.size());
    }

    private static List<StoredQuestion> stage(List<StoredQuestion> questions, int stage) {
        return questions.stream().filter(row -> row.stage() == stage).toList();
    }

    private static int correct(List<StoredQuestion> questions) {
        return (int) questions.stream().filter(row -> Objects.equals(row.chosenIndex(), row.answerIndex())).count();
    }

    private static List<String> options(StoredQuestion row) {
        return Stream.of(row.optionA(), row.optionB(), row.optionC(), row.optionD()).filter(Objects::nonNull).toList();
    }
}
