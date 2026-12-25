package com.aiworldengine.modules.scenario.application;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** @param place building on the learner's map; without one the server keeps or assigns it */
public record ScenarioDraft(
        Long versionId,
        @NotBlank @Size(max = 128) String title,
        @NotBlank @Size(max = 512) String summary,
        @NotBlank @Pattern(regexp = "A1|A2|B1|B2|C1|C2") String difficulty,
        @NotBlank @Size(max = 64) String topic,
        @NotBlank @Size(max = 4000) String background,
        @NotBlank @Size(max = 128) String learnerRole,
        @NotBlank @Size(max = 128) String aiRole,
        @NotBlank @Size(max = 512) String communicationGoal,
        @NotBlank @Size(max = 1500) String openingText,
        @NotNull JsonNode rules,
        @NotNull JsonNode initialState,
        @NotNull JsonNode completionRules,
        @Pattern(regexp = PLACES, message = "地点无效") String place
) {
    /** Buildings made for one kind of scenario. The learner's map has a picture for every name listed here. */
    private static final String OWN_PLACES =
            "coffee|directions|hotel|restaurant|airport|clothes|doctor|interview|library|station";
    /** Houses that suit any scenario, handed out in this order. */
    static final List<String> COMMON_PLACES = List.of("house", "thatch", "cabin", "mill", "row", "market");
    static final String PLACES = OWN_PLACES + "|house|thatch|cabin|mill|row|market";

    ScenarioDraft at(String place) {
        return new ScenarioDraft(versionId, title, summary, difficulty, topic, background, learnerRole, aiRole,
                communicationGoal, openingText, rules, initialState, completionRules, place);
    }
}
