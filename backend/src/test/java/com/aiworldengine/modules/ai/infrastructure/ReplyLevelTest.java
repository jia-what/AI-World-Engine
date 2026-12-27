package com.aiworldengine.modules.ai.infrastructure;

import com.aiworldengine.modules.runtime.domain.DialogueLevel;
import com.aiworldengine.modules.runtime.domain.model.Proposal;
import com.aiworldengine.modules.runtime.domain.port.ProposalProvider;
import com.aiworldengine.shared.json.JsonSupport;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** The model hears about the chosen difficulty, and a reply far above it gets one second chance. */
class ReplyLevelTest {
    private static final String URL = "https://model.example.test/chat/completions";
    private static final String LONG = "Before I can hand over the key to your room I would kindly need to see some form of identification.";

    private final JsonSupport json = new JsonSupport(new ObjectMapper());
    private MockRestServiceServer server;
    private LlmProposalProvider provider;

    @BeforeEach
    void setUp() {
        var builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        var props = new AiProperties();
        props.setApiKey("test-only");
        props.setBaseUrl("https://model.example.test");
        var client = builder.build();
        provider = new LlmProposalProvider(props, new OpenAiCompatibleChatClient(props, client, client, json), json);
    }

    private String answer(String text, boolean named) {
        String proposal = json.write(Map.of("presentationText", text, "candidateEffects",
                Map.of("taskProgress", Map.of("named", named)), "lightweightHints", List.of()));
        return json.write(Map.of("choices", List.of(Map.of("message", Map.of("content", proposal)))));
    }

    private Proposal ask(DialogueLevel level) {
        return provider.propose(new ProposalProvider.ProposalContext(1L, "{}", "{}", "[]", "I am Li Ming.", level));
    }

    @Test
    void theChosenLevelIsInEveryRequestAndASimpleReplyIsTakenAsItIs() {
        server.expect(requestTo(URL))
                .andExpect(jsonPath("$.messages.length()").value(2))
                .andExpect(jsonPath("$.messages[0].content").value(allOf(containsString("CEFR level A1"),
                        containsString("At most 10 words in a sentence"), not(containsString("A2-B1")))))
                .andExpect(jsonPath("$.messages[1].content").value(containsString("Speak at CEFR level A1.")))
                .andRespond(withSuccess(answer("Thank you. Your passport, please?", true), MediaType.APPLICATION_JSON));
        assertEquals("Thank you. Your passport, please?", ask(DialogueLevel.A1).presentationText());
        server.verify();
    }

    @Test
    void theModelIsToldWhenTheLearnerDidNotSpeakEnglish() {
        for (String input : List.of("火车", "By train.")) {
            var said = containsString("This learnerInput is not in English");
            server.reset();
            server.expect(requestTo(URL))
                    .andExpect(jsonPath("$.messages[0].content").value(containsString("Only English counts")))
                    .andExpect(jsonPath("$.messages[1].content").value(input.equals("火车") ? said : not(said)))
                    .andRespond(withSuccess(answer("Sorry, in English, please?", false), MediaType.APPLICATION_JSON));
            provider.propose(new ProposalProvider.ProposalContext(1L, "{}", "{}", "[]", input, DialogueLevel.A1));
            server.verify();
        }
    }

    @Test
    void aReplyFarAboveTheLevelIsSaidAgainWithoutTouchingTheProgress() {
        server.expect(requestTo(URL)).andRespond(withSuccess(answer(LONG, true), MediaType.APPLICATION_JSON));
        server.expect(requestTo(URL))
                .andExpect(jsonPath("$.messages.length()").value(4))
                .andExpect(jsonPath("$.messages[3].content").value(containsString("too hard for CEFR level A1")))
                .andRespond(withSuccess(answer("Thank you. Can I see your passport?", false), MediaType.APPLICATION_JSON));
        var proposal = ask(DialogueLevel.A1);
        assertEquals("Thank you. Can I see your passport?", proposal.presentationText());
        assertEquals(true, json.readTree(proposal.candidateEffectsJson()).at("/taskProgress/named").asBoolean());
        server.verify();
    }

    @Test
    void theFirstReplyStaysWhenTheSecondIsNoBetterOrFails() {
        server.expect(requestTo(URL)).andRespond(withSuccess(answer(LONG, true), MediaType.APPLICATION_JSON));
        server.expect(requestTo(URL)).andRespond(withSuccess(answer(LONG + " " + LONG, true), MediaType.APPLICATION_JSON));
        assertEquals(LONG, ask(DialogueLevel.A1).presentationText());
        server.verify();
        server.reset();
        server.expect(requestTo(URL)).andRespond(withSuccess(answer(LONG, true), MediaType.APPLICATION_JSON));
        server.expect(requestTo(URL)).andRespond(withServerError());
        assertEquals(LONG, ask(DialogueLevel.A1).presentationText());
        server.verify();
    }

    @Test
    void theSameReplyIsFineForAHigherLevel() {
        server.expect(requestTo(URL)).andRespond(withSuccess(answer(LONG, true), MediaType.APPLICATION_JSON));
        assertEquals(LONG, ask(DialogueLevel.B1).presentationText());
        server.verify();
    }
}
