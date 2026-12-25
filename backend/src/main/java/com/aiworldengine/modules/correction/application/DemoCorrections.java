package com.aiworldengine.modules.correction.application;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Offline corrections for demonstrations without a model. It knows a few common learner mistakes only. */
final class DemoCorrections {
    private record Rule(Pattern pattern, String replacement, String explanation) {
    }

    record Result(String correctedText, String explanation) {
    }

    private static final List<Rule> RULES = List.of(
            rule("\\b(I|you|we|they) has\\b", "$1 have", "主语是 I、you、we、they 时用 have，has 用于第三人称单数。"),
            rule("(?<!\\b(?:do|does|did|can|could|will|would|should|may|might|must|let) )\\b(he|she|it) have\\b", "$1 has", "主语是第三人称单数时用 has。"),
            rule("\\bI is\\b", "I am", "主语 I 搭配 am。"),
            rule("\\b(you|we|they) is\\b", "$1 are", "主语是 you、we、they 时用 are。"),
            rule("\\bI am agree\\b", "I agree", "agree 是动词，前面不加 am。"),
            rule("\\bI very (like|want|love)\\b", "I really $1", "very 不能直接修饰动词，用 really。"),
            rule("\\b(want|like|need) (check|order|pay|book|go|see|have|buy)\\b", "$1 to $2",
                    "want、like、need 后面接动词时要加 to。"),
            rule("\\b(a) (apple|egg|orange|hour|umbrella|English|early|empty|extra)\\b", "$1n $2", "以元音音素开头的词前面用 an。"),
            rule("\\bhow much people\\b", "how many people", "people 可数，用 how many。")
    );

    private DemoCorrections() {
    }

    static Result correct(String original) {
        String corrected = original;
        List<String> reasons = new ArrayList<>();
        for (Rule rule : RULES) {
            String next = rule.pattern().matcher(corrected).replaceAll(rule.replacement());
            if (!next.equals(corrected)) {
                corrected = next;
                reasons.add(rule.explanation());
            }
        }
        return new Result(corrected, reasons.isEmpty()
                ? "模拟模式只检查少数常见错误，这句话没有命中。接入真实模型后会给出完整点评。" : String.join("", reasons));
    }

    private static Rule rule(String pattern, String replacement, String explanation) {
        return new Rule(Pattern.compile(pattern, Pattern.CASE_INSENSITIVE), replacement, explanation);
    }
}
