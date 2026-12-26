package com.aiworldengine.modules.scenario.application;

import com.aiworldengine.modules.runtime.domain.DialogueLevel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/**
 * What an administrator writes about a scenario. How it is stored is up to {@link ScenarioRules}.
 *
 * @param openings  first line of the AI by band, see {@link DialogueLevel#band()}; at least the suggested one
 * @param boundary  what the AI may talk about and what it must not do
 * @param surprises small incidents; one of them happens in a practice from B1 on
 * @param place     building on the learner's map; without one the server keeps or assigns it
 * @param focus     what the scenario trains most, for the recommendation; may stay open
 * @param room      picture behind the conversation; null for the one that belongs to the building
 */
public record ScenarioDraft(
        Long versionId,
        @NotBlank @Size(max = 128) @Pattern(regexp = TITLE, message = TITLE_HINT) String title,
        @NotBlank @Size(max = 512) String summary,
        @NotBlank @Pattern(regexp = "A1|A2|B1|B2|C1|C2") String difficulty,
        @NotBlank @Size(max = 64) String topic,
        @NotBlank @Size(max = 4000) String background,
        @NotBlank @Size(max = 128) String learnerRole,
        @NotBlank @Size(max = 128) String aiRole,
        @NotBlank @Size(max = 512) String communicationGoal,
        @NotNull(message = "请填写开场白") Map<
                @Pattern(regexp = "basic|middle|high", message = "开场白的难度无效") String,
                @Size(max = 600, message = "开场白不能超过 600 个字符") String> openings,
        @Size(max = 500, message = "聊天范围不能超过 500 个字符") String boundary,
        @Size(max = 3, message = "小插曲最多 3 个")
        List<@NotBlank(message = "小插曲不能为空") @Size(max = 200, message = "小插曲不能超过 200 个字符") String> surprises,
        @NotNull(message = "请填写任务") @Size(min = 1, max = 6, message = "任务须为 1 到 6 个")
        List<@NotNull(message = "任务不能为空") @Valid Task> tasks,
        @Pattern(regexp = PLACES, message = "地点无效") String place,
        @Pattern(regexp = FOCUSES, message = "重点无效") String focus,
        @Pattern(regexp = ROOMS, message = "室内画面无效") String room
) {
    /** At least two characters, one of them a letter or a Chinese character. The form in the browser checks the same. */
    public static final String TITLE = "(?=\\P{L}*\\p{L})\\s*\\S.*\\S\\s*";
    public static final String TITLE_HINT = "名称至少 2 个字，不能全是数字或符号";

    /** One sentence about what happens, for the AI to work from. */
    public static final String IDEA = "(?s)(?=(\\P{L}*\\p{L}){4})\\s*\\S.{6,}\\S\\s*";
    public static final String IDEA_HINT = "请用至少 8 个字说说会发生什么";

    /** Buildings made for one kind of scenario. The learner's map has a picture for every name listed here. */
    private static final String OWN_PLACES =
            "coffee|directions|hotel|restaurant|airport|clothes|doctor|interview|library|station";
    /** Houses that suit any scenario, handed out in this order. */
    static final List<String> COMMON_PLACES = List.of("house", "thatch", "cabin", "mill", "row", "market");
    public static final String PLACES = OWN_PLACES + "|house|thatch|cabin|mill|row|market";

    /** Pictures behind the conversation. Must list the same names as ROOMS in places.ts. */
    public static final String ROOMS = "coffee|directions|hotel|restaurant|airport|clothes|doctor|interview|hall|parlour|shop"
            + "|tickets|barber|cinema|stars|camp|counter|bazaar|beach|kitchen|club|classroom|workshop|yard|park|trail";

    /** The skills a scenario can train; how the tasks were done is judged everywhere. */
    public static final String FOCUSES = "grammar|words|tone";

    ScenarioDraft at(String place) {
        return new ScenarioDraft(versionId, title, summary, difficulty, topic, background, learnerRole, aiRole,
                communicationGoal, openings, boundary, surprises, tasks, place, focus, room);
    }

    /** The line for the suggested difficulty, which also stands in for bands without one. */
    public String openingText() {
        return openings.get(DialogueLevel.of(difficulty).band());
    }

    /**
     * @param key         name in the stored progress; empty for a new task
     * @param label       what the learner sees
     * @param description when the AI may tick it off
     * @param example     model answer of the hint
     * @param optional    not needed to finish the conversation
     */
    public record Task(
            String key,
            @NotBlank(message = "请填写任务名称") @Size(max = 40, message = "任务名称不能超过 40 个字符") String label,
            @NotBlank(message = "请填写任务怎样算完成") @Size(max = 300, message = "任务说明不能超过 300 个字符") String description,
            @NotBlank(message = "请填写任务的英文例句") @Size(max = 300, message = "例句不能超过 300 个字符") String example,
            boolean optional
    ) {
    }
}
