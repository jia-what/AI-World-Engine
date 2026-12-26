package com.aiworldengine.modules.instance.application.feedback;

import com.aiworldengine.modules.correction.application.DemoCorrections;
import com.aiworldengine.modules.correction.domain.ErrorType;
import com.aiworldengine.modules.correction.domain.Skill;
import com.aiworldengine.modules.instance.application.feedback.LearningFeedbackDraft.Line;
import com.aiworldengine.modules.instance.application.feedback.LearningFeedbackDraft.Mistake;
import com.aiworldengine.modules.instance.application.feedback.LearningFeedbackDraft.Score;
import com.aiworldengine.modules.instance.application.feedback.LearningFeedbackDraft.Tasks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What can be said without a model: for demonstrations, and when the model does not answer. A few fixed rules find a
 * few common mistakes only, so finding none is never worth full marks.
 */
public final class RuleBasedLearningFeedback {
    static final int MAX_MISTAKES = 6;
    /** One sentence that asks for something bluntly. Group 1 is "to", group 2 what the learner asks for. */
    private static final Pattern BLUNT = Pattern.compile(
            "(?:oh,?\\s*)?(?:sorry,?\\s*)?(?:i (?:want|need)(\\s+to)?|give me)\\s+([^.?!]+)[.?!]*", Pattern.CASE_INSENSITIVE);
    private static final Pattern ACTION = Pattern.compile(
            "(order|pay|book|buy|see|change|try|rent)\\b.*", Pattern.CASE_INSENSITIVE);
    private static final Pattern THING = Pattern.compile(
            "(an?|the|some|that|this|one|two|three|\\d+)\\b.*", Pattern.CASE_INSENSITIVE);
    private static final Pattern POLITE = Pattern.compile("\\b(please|thank you|thanks)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern GREETING = Pattern.compile("(hello|hi|good (morning|afternoon|evening))\\b.*",
            Pattern.CASE_INSENSITIVE);
    private static final int LONG_SENTENCE = 8;

    private RuleBasedLearningFeedback() {
    }

    public static LearningFeedbackDraft fromTranscript(String title, List<Line> lines) {
        List<Mistake> mistakes = lines.stream().map(RuleBasedLearningFeedback::check).filter(Objects::nonNull).toList();
        Map<Skill, Score> scores = new EnumMap<>(Skill.class);
        for (Skill skill : List.of(Skill.GRAMMAR, Skill.WORDS, Skill.TONE)) {
            scores.put(skill, score(skill, mistakes.stream().filter(item -> item.type().skill() == skill).count(), lines.size()));
        }
        return new LearningFeedbackDraft("你聊完了“" + title + "”，一共说了 " + lines.size() + " 次话。", strengths(lines),
                mistakes.stream().limit(MAX_MISTAKES).toList(), scores, "rules");
    }

    /** The more of the lines have a mistake of this kind, the fewer stars. */
    private static Score score(Skill skill, long wrong, int lines) {
        if (wrong == 0) {
            return new Score(4, "没有查到常见的问题。");
        }
        return new Score(Math.max(1, 4 - (int) Math.ceil(3.0 * wrong / lines)), switch (skill) {
            case GRAMMAR -> "有 " + wrong + " 句话的语法要改。";
            case WORDS -> "有 " + wrong + " 句话用词不合适。";
            default -> "有 " + wrong + " 句话说得太直接，可以更客气。";
        });
    }

    /** Known for certain, whoever judges the rest. A task solved with the model answer counts half. */
    static Score taskScore(Tasks tasks) {
        double own = tasks.done() - tasks.withExample() / 2.0;
        String text = tasks.done() < tasks.total()
                ? tasks.total() + " 个任务完成了 " + tasks.done() + " 个" : tasks.total() + " 个任务都完成了";
        return new Score(tasks.total() == 0 ? 5 : (int) Math.max(1, Math.floor(5 * own / tasks.total())),
                text + (tasks.withExample() == 0 ? "，没有看例句。" : "，其中 " + tasks.withExample() + " 个看了例句。"));
    }

    private static List<String> strengths(List<Line> lines) {
        List<String> found = new ArrayList<>();
        if (!lines.isEmpty() && GREETING.matcher(lines.get(0).text()).matches()) {
            found.add("一开口先打招呼，再说事情。");
        }
        if (lines.stream().anyMatch(line -> POLITE.matcher(line.text()).find())) {
            found.add("用上了 please、thank you 这样的礼貌用语。");
        }
        lines.stream().map(line -> line.text().split("\\s+").length).max(Comparator.naturalOrder())
                .filter(words -> words >= LONG_SENTENCE).ifPresent(words -> found.add("最长的一次说了 " + words + " 个词，不只是蹦单词。"));
        if (found.isEmpty()) {
            found.add("全程用英语把对话聊完了。");
        }
        return found;
    }

    static Mistake check(Line line) {
        DemoCorrections.Result result = DemoCorrections.correct(line.text());
        String polite = politer(result.correctedText());
        if (polite == null) {
            return result.type() == null ? null : new Mistake(line, result.correctedText(), result.type(), result.explanation());
        }
        String reason = "直接说 want、need 或 give me 像在下命令，用 Could I …, please? 更客气。";
        return result.type() == null ? new Mistake(line, polite, ErrorType.TONE, reason)
                : new Mistake(line, polite, result.type(), result.explanation() + reason);
    }

    /** Turns a blunt request into a question, or returns null when the line is not clearly one. */
    static String politer(String line) {
        Matcher request = BLUNT.matcher(line.strip());
        if (!request.matches() || POLITE.matcher(line).find()) {
            return null;
        }
        String wish = request.group(2).strip();
        if (ACTION.matcher(wish).matches()) {
            return "Could I " + wish + ", please?";
        }
        return request.group(1) == null && THING.matcher(wish).matches() ? "Could I have " + wish + ", please?" : null;
    }
}
