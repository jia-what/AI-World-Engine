package com.aiworldengine.modules.leveltest.application;

import com.aiworldengine.modules.admin.application.AdminLogs;
import com.aiworldengine.modules.admin.application.AdminLogs.Action;
import com.aiworldengine.modules.leveltest.infrastructure.LevelTestMapper;
import com.aiworldengine.modules.leveltest.infrastructure.QuestionBankMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.web.Paging;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The question bank of the level test. Finished tests are shown and counted from the questions themselves, so what has
 * been in a test is never changed or removed: an edit stops the old unit and stores a new one.
 */
@Service
public class QuestionBankService {
    static final Map<String, String> KINDS = Map.of("use", "选词", "cloze", "短文填空", "notice", "读短文", "dialogue", "听对话");
    /** A stage has to stay as long as it was planned, whichever texts are drawn. */
    private static final Map<String, Integer> QUESTIONS = Map.of("use", 1, "cloze", 5, "notice", 1, "dialogue", 1);
    private static final Pattern GAP = Pattern.compile("\\[(\\d+)]");
    private static final int MAX_EXPORT = 5000;
    private final QuestionBankMapper mapper;
    private final LevelTestMapper tests;
    private final AdminLogs logs;

    public QuestionBankService(QuestionBankMapper mapper, LevelTestMapper tests, AdminLogs logs) {
        this.mapper = mapper;
        this.tests = tests;
        this.logs = logs;
    }

    /** @param options three or four; answer counts from 0 */
    public record Question(String prompt, List<String> options, Integer answer, String explanation) {
    }

    /** @param body the text, null for a question of its own */
    public record Unit(String kind, String level, String body, List<Question> questions) {
    }

    /**
     * @param ref     q or p followed by the number, for a single question or a text
     * @param tests   tests it was part of; answers and correct count its questions in them
     */
    public record Managed(String ref, String kind, String level, String body, List<Question> questions, boolean active,
                          int tests, int answers, int correct) {
    }

    public record Page(List<Managed> items, QuestionBankMapper.Counts counts, int size) {
    }

    /** @param problems empty when everything can be stored */
    public record Checked(int units, int questions, List<Problem> problems) {
    }

    public record Problem(int row, String text) {
    }

    public Page list(Paging paging, String level, String kind, Boolean active, String keyword) {
        String text = keyword == null || keyword.isBlank() ? null : keyword.strip();
        return new Page(units(mapper.list(level, kind, active, text, paging.size(), paging.offset())),
                mapper.count(level, kind, text), paging.size());
    }

    /** Everything the filters let through, for a file. */
    @Transactional
    public List<Managed> export(String level, String kind, Boolean active, String keyword) {
        String text = keyword == null || keyword.isBlank() ? null : keyword.strip();
        List<Managed> units = units(mapper.list(level, kind, active, text, MAX_EXPORT, 0));
        logs.write(Action.QUESTION_EXPORT, "水平测试题库", units.size() + " 组题");
        return units;
    }

    private List<Managed> units(List<QuestionBankMapper.Unit> rows) {
        List<Managed> result = new ArrayList<>();
        Map<Boolean, Map<Long, List<Question>>> questions = new HashMap<>();
        Map<Boolean, Map<Long, QuestionBankMapper.Use>> uses = new HashMap<>();
        for (boolean text : new boolean[]{true, false}) {
            List<Long> ids = rows.stream().filter(row -> row.text() == text).map(QuestionBankMapper.Unit::id).toList();
            questions.put(text, ids.isEmpty() ? Map.of() : mapper.questions(text, ids).stream().collect(Collectors.groupingBy(
                    QuestionBankMapper.Question::unitId, Collectors.mapping(QuestionBankService::view, Collectors.toList()))));
            uses.put(text, ids.isEmpty() ? Map.of() : mapper.uses(text, ids).stream()
                    .collect(Collectors.toMap(QuestionBankMapper.Use::unitId, Function.identity())));
        }
        for (QuestionBankMapper.Unit row : rows) {
            QuestionBankMapper.Use use = uses.get(row.text()).getOrDefault(row.id(), new QuestionBankMapper.Use(row.id(), 0, 0, 0));
            result.add(new Managed((row.text() ? "p" : "q") + row.id(), row.kind(), row.level(), row.body(),
                    questions.get(row.text()).getOrDefault(row.id(), List.of()), row.active(), use.tests(), use.answers(),
                    use.correct()));
        }
        return result;
    }

    private static Question view(QuestionBankMapper.Question row) {
        return new Question(row.prompt(), Stream.of(row.optionA(), row.optionB(), row.optionC(), row.optionD())
                .filter(Objects::nonNull).toList(), row.answerIndex(), row.explanation());
    }

    @Transactional
    public void create(Unit input) {
        Unit unit = clean(input);
        requireValid(unit, 0);
        store(unit);
        logs.write(Action.QUESTION_CREATE, name(unit), null);
    }

    /** @return true when the old one had to be kept for past results, so that a new one took its place */
    @Transactional
    public boolean edit(String ref, Unit input) {
        QuestionBankMapper.Unit old = lock(ref);
        Unit unit = clean(input);
        if (!old.kind().equals(unit.kind())) {
            throw new BusinessException("VALIDATION_ERROR", "题型不能改，请另外新建一组题");
        }
        if (unit.equals(content(old))) {
            return false;
        }
        requireValid(unit, old.id());
        Map<String, Integer> before = stock();
        boolean used = used(old);
        if (used) {
            use(old, false);
            long id = store(unit);
            if (!old.active()) {
                use(new QuestionBankMapper.Unit(id, old.text(), unit.level(), unit.kind(), unit.body(), true), false);
            }
        } else {
            if (old.text()) {
                mapper.updateText(old.id(), unit.level(), unit.body());
            }
            // The number of questions belongs to the kind, which cannot change, so every row finds its successor.
            List<Long> rows = old.text() ? mapper.lockQuestionsOf(old.id()) : List.of(old.id());
            for (int i = 0; i < rows.size(); i++) {
                Map<String, Object> row = row(unit, unit.questions().get(i));
                row.put("id", rows.get(i));
                mapper.updateQuestion(row);
            }
        }
        requireEnough(before);
        logs.write(Action.QUESTION_EDIT, name(unit), used ? "旧题已经有人做过，停用保留，改后的存为新题" : null);
        return used;
    }

    @Transactional
    public void setActive(String ref, boolean active) {
        QuestionBankMapper.Unit unit = lock(ref);
        if (unit.active() == active) {
            return;
        }
        Unit content = content(unit);
        if (active && same(content, unit.id())) {
            throw new BusinessException("VALIDATION_ERROR", "题库里已经有一组相同的题在用");
        }
        Map<String, Integer> before = stock();
        use(unit, active);
        requireEnough(before);
        logs.write(active ? Action.QUESTION_USE : Action.QUESTION_STOP, name(content), null);
    }

    @Transactional
    public void delete(String ref) {
        QuestionBankMapper.Unit unit = lock(ref);
        if (used(unit)) {
            throw new BusinessException("QUESTION_USED", "这组题已经有人做过，只能停用，这样以前的成绩还能看");
        }
        String name = name(content(unit));
        Map<String, Integer> before = stock();
        if (unit.text()) {
            mapper.deleteQuestionsOf(unit.id());
            mapper.deleteText(unit.id());
        } else {
            mapper.deleteQuestion(unit.id());
        }
        requireEnough(before);
        logs.write(Action.QUESTION_DELETE, name, null);
    }

    /**
     * Checks a file and, when nothing is wrong with it, stores all of it.
     *
     * @param save false to only look
     */
    @Transactional
    public Checked importAll(QuestionWorkbook.Content file, boolean save) {
        List<Problem> problems = new ArrayList<>(file.problems());
        Set<String> seen = new HashSet<>();
        List<Unit> units = new ArrayList<>();
        for (QuestionWorkbook.Placed placed : file.units()) {
            Unit unit = clean(placed.unit());
            List<String> wrong = problems(unit);
            if (wrong.isEmpty() && same(unit, 0)) {
                wrong = List.of("题库里已经有这组题");
            } else if (wrong.isEmpty() && !seen.add(key(unit))) {
                wrong = List.of("和文件里前面的题重复");
            }
            wrong.forEach(text -> problems.add(new Problem(placed.row(), text)));
            units.add(unit);
        }
        problems.sort(Comparator.comparingInt(Problem::row));
        int questions = units.stream().mapToInt(unit -> unit.questions().size()).sum();
        if (problems.isEmpty() && units.isEmpty()) {
            problems.add(new Problem(2, "文件里没有题目"));
        }
        if (save && problems.isEmpty()) {
            units.forEach(this::store);
            logs.write(Action.QUESTION_IMPORT, "水平测试题库", units.size() + " 组，共 " + questions + " 道题");
        }
        return new Checked(units.size(), questions, problems);
    }

    private QuestionBankMapper.Unit lock(String ref) {
        long id = Long.parseLong(ref.substring(1));
        QuestionBankMapper.Unit unit = ref.startsWith("p") ? mapper.lockText(id) : mapper.lockQuestion(id);
        if (unit == null) {
            throw new BusinessException("NOT_FOUND", "题目不存在，可能已被删除");
        }
        if (unit.text()) {
            mapper.lockQuestionsOf(id);
        }
        return unit;
    }

    private boolean used(QuestionBankMapper.Unit unit) {
        return !mapper.uses(unit.text(), List.of(unit.id())).isEmpty();
    }

    private Unit content(QuestionBankMapper.Unit unit) {
        return new Unit(unit.kind(), unit.level(), unit.body(),
                mapper.questions(unit.text(), List.of(unit.id())).stream().map(QuestionBankService::view).toList());
    }

    private void use(QuestionBankMapper.Unit unit, boolean active) {
        if (unit.text()) {
            mapper.useText(unit.id(), active);
        } else {
            mapper.useQuestion(unit.id(), active);
        }
    }

    /** @return the number of the new unit */
    private long store(Unit unit) {
        if (unit.body() == null) {
            return storeQuestion(unit, unit.questions().get(0), null);
        }
        Map<String, Object> row = new HashMap<>(Map.of("code", code(), "level", unit.level(), "kind", unit.kind(),
                "body", unit.body()));
        mapper.insertText(row);
        long text = ((Number) row.get("id")).longValue();
        unit.questions().forEach(question -> storeQuestion(unit, question, text));
        return text;
    }

    private long storeQuestion(Unit unit, Question question, Long text) {
        Map<String, Object> row = row(unit, question);
        row.put("code", code());
        row.put("text", text);
        mapper.insertQuestion(row);
        return ((Number) row.get("id")).longValue();
    }

    private static Map<String, Object> row(Unit unit, Question question) {
        Map<String, Object> row = new HashMap<>(Map.of("level", unit.level(), "prompt", question.prompt(),
                "a", question.options().get(0), "b", question.options().get(1), "c", question.options().get(2),
                "answer", question.answer(), "explanation", question.explanation()));
        row.put("d", question.options().size() > 3 ? question.options().get(3) : null);
        return row;
    }

    private static String code() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    private Map<String, Integer> stock() {
        return tests.stock().stream().collect(Collectors.toMap(row -> row.level() + row.kind(), LevelTestMapper.Stock::amount));
    }

    /** Nobody could start a test any more if one level ran out of a kind. */
    private void requireEnough(Map<String, Integer> before) {
        Map<String, Integer> now = stock();
        for (String level : LevelTestService.LEVELS) {
            for (String kind : KINDS.keySet()) {
                int left = now.getOrDefault(level + kind, 0);
                int needed = LevelTestService.needed(kind);
                if (left < needed && left < before.getOrDefault(level + kind, 0)) {
                    throw new BusinessException("QUESTION_NEEDED", level + " 的" + KINDS.get(kind) + "题至少要留 " + needed
                            + " 组在用，不然没法出卷。请先补上新题");
                }
            }
        }
    }

    private void requireValid(Unit unit, long except) {
        List<String> problems = problems(unit);
        if (problems.isEmpty() && same(unit, except)) {
            problems = List.of("题库里已经有一组相同的题在用");
        }
        if (!problems.isEmpty()) {
            throw new BusinessException("VALIDATION_ERROR", String.join("；", problems));
        }
    }

    private boolean same(Unit unit, long except) {
        return unit.body() == null ? mapper.sameQuestion(unit.questions().get(0).prompt(), except) > 0
                : mapper.sameText(unit.body(), except) > 0;
    }

    private static String key(Unit unit) {
        return unit.body() == null ? "q" + unit.questions().get(0).prompt() : "p" + unit.body();
    }

    private static String name(Unit unit) {
        String text = (unit.body() == null ? unit.questions().get(0).prompt() : unit.body()).replace('\n', ' ');
        return unit.level() + " " + KINDS.get(unit.kind()) + "：" + (text.length() > 60 ? text.substring(0, 60) + "…" : text);
    }

    /** Trims everything. The questions of a cloze text are named after their gaps. */
    private static Unit clean(Unit unit) {
        List<Question> questions = new ArrayList<>();
        for (Question question : unit.questions() == null ? List.<Question>of() : unit.questions()) {
            if (question == null) {
                continue;
            }
            List<String> options = question.options() == null ? List.of()
                    : question.options().stream().map(QuestionBankService::text).toList();
            // The fourth option may be left out.
            if (options.size() == 4 && options.get(3).isEmpty()) {
                options = options.subList(0, 3);
            }
            questions.add(new Question("cloze".equals(unit.kind()) ? "Gap " + (questions.size() + 1) : text(question.prompt()),
                    options, question.answer(), text(question.explanation())));
        }
        String body = text(unit.body()).replace("\r\n", "\n");
        return new Unit(unit.kind(), unit.level(), body.isEmpty() ? null : body, questions);
    }

    private static String text(String value) {
        return value == null ? "" : value.strip();
    }

    static List<String> problems(Unit unit) {
        List<String> found = new ArrayList<>();
        if (unit.kind() == null || !KINDS.containsKey(unit.kind())) {
            return List.of("题型要填选词、短文填空、读短文或听对话");
        }
        if (unit.level() == null || !LevelTestService.LEVELS.contains(unit.level())) {
            found.add("难度要填 A1 到 C1");
        }
        boolean single = "use".equals(unit.kind());
        if (single && unit.body() != null) {
            found.add("选词题没有短文，请把题目写在“题目”里");
        } else if (!single && unit.body() == null) {
            found.add("请填写短文或对话");
        } else if (!single && unit.body().length() > 1000) {
            found.add("短文或对话最多 1000 个字符");
        }
        int expected = QUESTIONS.get(unit.kind());
        if (unit.questions().size() != expected) {
            found.add(KINDS.get(unit.kind()) + (expected == 1 ? "一组只能有 1 道题" : "一组要有 " + expected + " 道题")
                    + "，现在有 " + unit.questions().size() + " 道");
        }
        if ("cloze".equals(unit.kind()) && unit.body() != null) {
            List<Integer> gaps = GAP.matcher(unit.body()).results()
                    .map(gap -> Integer.valueOf(gap.group(1))).toList();
            if (!gaps.equals(List.of(1, 2, 3, 4, 5))) {
                found.add("短文里要按顺序标出 [1] 到 [5] 五个空");
            }
        }
        if ("dialogue".equals(unit.kind()) && unit.body() != null
                && !unit.body().lines().allMatch(line -> line.matches("[WM]: .*\\S.*"))) {
            found.add("对话每行要以 W: 或 M: 开头，分别表示女声和男声");
        }
        for (int i = 0; i < unit.questions().size(); i++) {
            String problem = problem(unit.questions().get(i));
            if (problem != null) {
                found.add((unit.questions().size() > 1 ? "第 " + (i + 1) + " 题：" : "") + problem);
            }
        }
        return found;
    }

    private static String problem(Question question) {
        List<String> options = question.options();
        if (question.prompt().isEmpty() || question.prompt().length() > 300) {
            return "请填写题目，最多 300 个字符";
        }
        if (options.size() < 3 || options.size() > 4 || options.stream().anyMatch(String::isEmpty)) {
            return "要有 3 或 4 个选项，中间不能空";
        }
        if (options.stream().anyMatch(option -> option.length() > 100)) {
            return "选项最多 100 个字符";
        }
        if (new HashSet<>(options).size() < options.size()) {
            return "有两个相同的选项";
        }
        if (question.answer() == null || question.answer() < 0 || question.answer() >= options.size()) {
            return "正确答案要是其中一个选项";
        }
        if (question.explanation().isEmpty() || question.explanation().length() > 300) {
            return "请填写解析，最多 300 个字符";
        }
        return null;
    }
}
