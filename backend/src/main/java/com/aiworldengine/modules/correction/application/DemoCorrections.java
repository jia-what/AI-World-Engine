package com.aiworldengine.modules.correction.application;

import com.aiworldengine.modules.correction.domain.ErrorType;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.aiworldengine.modules.correction.domain.ErrorType.AGREEMENT;
import static com.aiworldengine.modules.correction.domain.ErrorType.ARTICLE;
import static com.aiworldengine.modules.correction.domain.ErrorType.NUMBER;
import static com.aiworldengine.modules.correction.domain.ErrorType.PREPOSITION;
import static com.aiworldengine.modules.correction.domain.ErrorType.STRUCTURE;
import static com.aiworldengine.modules.correction.domain.ErrorType.TENSE;
import static com.aiworldengine.modules.correction.domain.ErrorType.WORD;

/** Offline corrections for demonstrations without a model. It knows a few common learner mistakes only. */
public final class DemoCorrections {
    private record Rule(Pattern pattern, String replacement, ErrorType type, String explanation) {
    }

    /** @param type the first kind of mistake found, or null when no rule applied */
    public record Result(String correctedText, String explanation, ErrorType type) {
    }

    private static final String SHORT_FORM = "ths、thx、u 是打字聊天用的缩写，说话时用完整的词。";
    private static final List<Rule> RULES = List.of(
            rule("\\b(yesterday,? (?:I|we|they|he|she)) go\\b", "$1 went", TENSE, "yesterday 说的是过去，go 要用过去式 went。"),
            rule("\\bI lose (my [a-z ]+? (?:yesterday|last night|this morning))\\b", "I lost $1", TENSE,
                    "事情已经发生了，lose 要用过去式 lost。"),
            rule("\\b(I|you|we|they) has\\b", "$1 have", AGREEMENT, "主语是 I、you、we、they 时用 have，has 用于第三人称单数。"),
            rule("(?<!\\b(?:do|does|did|can|could|will|would|should|may|might|must|let) )\\b(he|she|it) have\\b", "$1 has",
                    AGREEMENT, "主语是第三人称单数时用 has。"),
            rule("\\bI is\\b", "I am", AGREEMENT, "主语 I 搭配 am。"),
            rule("\\b(you|we|they) is\\b", "$1 are", AGREEMENT, "主语是 you、we、they 时用 are。"),
            rule("\\bI am agree\\b", "I agree", STRUCTURE, "agree 是动词，前面不加 am。"),
            rule("\\bI very (like|want|love)\\b", "I really $1", WORD, "very 不能直接修饰动词，用 really。"),
            rule("\\b(want|like|need) (check|order|pay|book|go|see|have|buy)\\b", "$1 to $2", STRUCTURE,
                    "want、like、need 后面接动词时要加 to。"),
            rule("\\b(a) (apple|egg|orange|hour|umbrella|English|early|empty|extra)\\b", "$1n $2", ARTICLE,
                    "以元音音素开头的词前面用 an。"),
            rule("\\bhow much people\\b", "how many people", NUMBER, "people 可数，用 how many。"),
            rule("\\binformations\\b", "information", NUMBER, "information 不可数，没有复数形式。"),
            rule("\\binformation are\\b", "information is", NUMBER, "information 不可数，后面用 is。"),
            rule("\\bfirst time to here\\b", "first time here", PREPOSITION, "here 本身就表示“到这里”，前面不加 to。"),
            rule("\\b(?:ths|thx|thanks?) u\\b", "thank you", WORD, SHORT_FORM),
            rule("\\b(?:ths|thx)\\b", "thanks", WORD, SHORT_FORM),
            rule("\\bu\\b", "you", WORD, SHORT_FORM)
    );

    private DemoCorrections() {
    }

    public static Result correct(String original) {
        String corrected = original;
        ErrorType type = null;
        List<String> reasons = new ArrayList<>();
        for (Rule rule : RULES) {
            String next = apply(rule, corrected);
            if (!next.equals(corrected)) {
                corrected = next;
                type = type == null ? rule.type() : type;
                if (!reasons.contains(rule.explanation())) {
                    reasons.add(rule.explanation());
                }
            }
        }
        return new Result(corrected, type == null
                ? "模拟模式只检查少数常见错误，这句话没有命中。接入真实模型后会给出完整点评。" : String.join("", reasons), type);
    }

    /** A capital letter at the beginning of the mistake stays one. */
    private static String apply(Rule rule, String text) {
        return rule.pattern().matcher(text).replaceAll(found -> {
            String better = rule.pattern().matcher(found.group()).replaceFirst(rule.replacement());
            return Matcher.quoteReplacement(Character.isUpperCase(found.group().charAt(0))
                    ? Character.toUpperCase(better.charAt(0)) + better.substring(1) : better);
        });
    }

    private static Rule rule(String pattern, String replacement, ErrorType type, String explanation) {
        return new Rule(Pattern.compile(pattern, Pattern.CASE_INSENSITIVE), replacement, type, explanation);
    }
}
