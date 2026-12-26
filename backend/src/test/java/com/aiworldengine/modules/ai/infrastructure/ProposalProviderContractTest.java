package com.aiworldengine.modules.ai.infrastructure;

import com.aiworldengine.modules.runtime.domain.DialogueLevel;
import com.aiworldengine.modules.runtime.domain.ProposalValidator;
import com.aiworldengine.modules.runtime.domain.port.ProposalProvider;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ProposalProviderContractTest {
    private final JsonSupport json = new JsonSupport(new ObjectMapper());
    private final ProposalValidator validator = new ProposalValidator(json);

    @Test
    void malformedLlmHintsSurviveAdapterAndAreRejectedBeforeCommit() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var props = new AiProperties();
        props.setApiKey("test-only");
        props.setBaseUrl("https://model.example.test");
        String output = "{\"presentationText\":\"Welcome\",\"candidateEffects\":{},\"lightweightHints\":{}}";
        server.expect(requestTo("https://model.example.test/chat/completions"))
                .andRespond(withSuccess(json.write(Map.of("choices", List.of(Map.of("message", Map.of("content", output))))), MediaType.APPLICATION_JSON));
        var client = builder.build();
        var provider = new LlmProposalProvider(props, new OpenAiCompatibleChatClient(props, client, client, json), json);
        var proposal = provider.propose(new ProposalProvider.ProposalContext(1L, "{}", "{}", "[]", "hi", DialogueLevel.A2));
        assertEquals("{}", proposal.lightweightHintsJson());
        assertEquals("PROPOSAL_REJECTED", assertThrows(BusinessException.class,
                () -> validator.validate(proposal, "{}", "{}", "{}")).getCode());
        server.verify();
    }

    @Test
    void existingMockHotelFlowStillSatisfiesStrictContract() {
        var provider = new MockProposalProvider(json);
        String progress = "{\"greeted\":false,\"providedName\":false,\"providedId\":false,\"receivedKey\":false}";
        String facts = "{\"location\":\"front_desk\",\"reservationName\":null}";
        String rules = "{\"requiredFlags\":[\"providedName\",\"providedId\",\"receivedKey\"]}";
        String status = "in_progress";
        for (String input : List.of("Hello, I want to check in.", "My name is Alice.", "Here is my passport.")) {
            String state = json.write(Map.of("taskProgress", json.readTree(progress), "facts", json.readTree(facts), "completionStatus", status));
            var proposal = provider.propose(new ProposalProvider.ProposalContext(1L, "{}", state, "[]", input, DialogueLevel.A2));
            var accepted = validator.validate(proposal, progress, facts, rules);
            progress = accepted.taskProgressJson();
            facts = accepted.factsJson();
            status = accepted.completionStatus();
            assertDoesNotThrow(() -> json.toList(accepted.lightweightHintsJson()));
        }
        assertEquals("ready_to_complete", status);
        assertEquals("Alice", json.toMap(facts).get("reservationName"));
    }
}
