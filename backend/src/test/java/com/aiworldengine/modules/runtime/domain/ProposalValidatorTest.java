package com.aiworldengine.modules.runtime.domain;

import com.aiworldengine.modules.runtime.domain.model.Proposal;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.aiworldengine.shared.json.JsonSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProposalValidatorTest {
    private ProposalValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ProposalValidator(new JsonSupport(new ObjectMapper()));
    }

    @Test
    void promotesToReadyWhenRequiredFlagsAreMetEvenIfLlmSaysInProgress() {
        Proposal proposal = new Proposal(
                "Here is your key. Enjoy your stay!",
                "{\"taskProgress\":{\"receivedKey\":true},\"completionStatus\":\"in_progress\"}",
                "[]"
        );
        ProposalValidator.ValidatedEffects result = validator.validate(
                proposal,
                "{\"greeted\":true,\"providedName\":true,\"providedId\":true,\"receivedKey\":false}",
                "{\"location\":\"front_desk\"}",
                "{\"requiredFlags\":[\"providedName\",\"providedId\",\"receivedKey\"]}"
        );
        assertEquals("ready_to_complete", result.completionStatus());
    }

    @Test
    void clampsLlmCompletedToReadyToComplete() {
        Proposal proposal = new Proposal(
                "All done.",
                "{\"completionStatus\":\"completed\"}",
                "[]"
        );
        ProposalValidator.ValidatedEffects result = validator.validate(
                proposal,
                "{\"greeted\":true,\"providedName\":true,\"providedId\":true,\"receivedKey\":true}",
                "{}",
                "{\"requiredFlags\":[\"providedName\",\"providedId\",\"receivedKey\"]}"
        );
        assertEquals("ready_to_complete", result.completionStatus());
    }

    @Test
    void keepsInProgressWhenRequiredFlagsAreMissing() {
        Proposal proposal = new Proposal(
                "May I see your passport?",
                "{\"completionStatus\":\"ready_to_complete\"}",
                "[]"
        );
        ProposalValidator.ValidatedEffects result = validator.validate(
                proposal,
                "{\"greeted\":true,\"providedName\":true,\"providedId\":false,\"receivedKey\":false}",
                "{}",
                "{\"requiredFlags\":[\"providedName\",\"providedId\",\"receivedKey\"]}"
        );
        assertEquals("in_progress", result.completionStatus());
    }

    @Test
    void extraTurnsAreThoseAfterTheGoalTurn() {
        String rules = "{\"requiredFlags\":[\"providedName\",\"providedId\",\"receivedKey\"],\"maxExtraTurns\":2}";
        String notReady = "{\"taskProgress\":{\"providedName\":true,\"providedId\":false,\"receivedKey\":false}}";
        String ready = "{\"taskProgress\":{\"providedName\":true,\"providedId\":true,\"receivedKey\":true},\"completionStatus\":\"ready_to_complete\"}";
        ProposalValidator.EpilogueLimit limit = validator.evaluateEpilogue(
                true,
                java.util.List.of("{}", notReady, ready, ready, ready),
                rules
        );
        assertEquals(2, limit.extraTurnsUsed());
        assertEquals(0, limit.extraTurnsRemaining());
        assertEquals(false, limit.canContinue());
    }

    @Test
    void allowsTwoEpilogueTurnsByDefault() {
        String rules = "{\"requiredFlags\":[\"ordered\",\"paid\"]}";
        String ready = "{\"taskProgress\":{\"ordered\":true,\"paid\":true}}";
        ProposalValidator.EpilogueLimit afterGoal = validator.evaluateEpilogue(true, java.util.List.of(ready), rules);
        assertEquals(2, afterGoal.maxExtraTurns());
        assertEquals(0, afterGoal.extraTurnsUsed());
        assertEquals(true, afterGoal.canContinue());
        ProposalValidator.EpilogueLimit afterOneExtra = validator.evaluateEpilogue(true, java.util.List.of(ready, ready), rules);
        assertEquals(1, afterOneExtra.extraTurnsRemaining());
        assertEquals(true, afterOneExtra.canContinue());
    }
}
