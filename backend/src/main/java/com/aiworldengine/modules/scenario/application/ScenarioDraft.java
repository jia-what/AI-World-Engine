package com.aiworldengine.modules.scenario.application;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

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
        @NotNull JsonNode completionRules
) {
}
