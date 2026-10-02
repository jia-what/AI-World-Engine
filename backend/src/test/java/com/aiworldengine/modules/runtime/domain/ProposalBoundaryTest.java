package com.aiworldengine.modules.runtime.domain;

import com.aiworldengine.modules.runtime.domain.model.Proposal;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class ProposalBoundaryTest {
    private final JsonSupport json = new JsonSupport(new ObjectMapper());
    private final ProposalValidator validator = new ProposalValidator(json);
    private ProposalValidator.ValidatedEffects validate(String effects, String hints) {
        return validator.validate(new Proposal("Welcome", effects, hints),
                "{\"greeted\":true,\"providedName\":false}",
                "{\"location\":\"front_desk\",\"reservationName\":null,\"existing\":\"known\"}",
                "{\"requiredFlags\":[\"providedName\"]}");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "[]", "null", "{\"extra\":true}",
            "{\"taskProgress\":[]}", "{\"taskProgress\":null}", "{\"facts\":4}",
            "{\"taskProgress\":{\"unknown\":true}}", "{\"taskProgress\":{\"providedName\":1}}",
            "{\"taskProgress\":{\"providedName\":\"true\"}}", "{\"taskProgress\":{\"greeted\":false}}",
            "{\"facts\":{\"roomNumber\":405}}", "{\"facts\":{\"location\":\"airport\"}}",
            "{\"facts\":{\"reservationName\":42}}", "{\"facts\":{\"reservationName\":{}}}",
            "{\"facts\":{\"existing\":null}}", "{\"facts\":{\"existing\":true}}",
            "{\"facts\":{\"reservationName\":\" \"}}", "{\"completionStatus\":null}",
            "{\"completionStatus\":false}", "{\"completionStatus\":\"abandoned\"}"})
    void rejectsIllegalEffects(String effects) {
        assertEquals("PROPOSAL_REJECTED", assertThrows(BusinessException.class, () -> validate(effects, "[]")).getCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "{}", "null", "[1]", "[{}]",
            "[{\"original\":\"hi\",\"suggestion\":false}]",
            "[{\"original\":\"hi\",\"suggestion\":\" \"}]",
            "[{\"original\":\"hi\",\"suggestion\":\"hello\",\"extra\":1}]"})
    void rejectsHintsBeforeAnyCommit(String hints) {
        assertEquals("PROPOSAL_REJECTED", assertThrows(BusinessException.class,
                () -> validate("{\"taskProgress\":{\"providedName\":true}}", hints)).getCode());
    }

    @Test
    void allowsDeclaredNullableTextAndReturnsResponseReadyHints() {
        var result = validate("{\"taskProgress\":{\"providedName\":true},\"facts\":{\"reservationName\":\"Alice\"}}",
                "[{\"original\":\"hi\",\"suggestion\":\"hello\"}]");
        assertEquals("ready_to_complete", result.completionStatus());
        assertEquals("Alice", json.toMap(result.factsJson()).get("reservationName"));
        assertEquals(1, json.toList(result.lightweightHintsJson()).size());
        assertEquals("[]", validate("{}", null).lightweightHintsJson());
    }

    @Test
    void limitsFactTextLength() {
        assertThrows(BusinessException.class, () -> validate("{\"facts\":{\"reservationName\":\"" + "x".repeat(257) + "\"}}", "[]"));
    }
}
