package com.aiworldengine.modules.ai.infrastructure;

import com.aiworldengine.modules.runtime.domain.model.Proposal;
import com.aiworldengine.modules.runtime.domain.port.ProposalProvider;
import com.aiworldengine.shared.json.JsonSupport;
import com.aiworldengine.shared.text.EnglishText;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name={"app.ai.provider"}, havingValue="mock", matchIfMissing=true)
public class MockProposalProvider
implements ProposalProvider {
    private static final Pattern NAME_PATTERN = Pattern.compile("(?:my name is|i(?:'| a)?m|name is|reservation (?:under|for))\\s+([A-Za-z][A-Za-z\\-']{1,40})", 2);
    private final JsonSupport jsonSupport;

    public MockProposalProvider(JsonSupport jsonSupport) {
        this.jsonSupport = jsonSupport;
    }

    @Override
    public Proposal propose(ProposalProvider.ProposalContext context) {
        if (!EnglishText.isEnglish(context.inputText())) {
            return new Proposal("Sorry, I only speak English. Could you say that in English, please?", "{}", "[]");
        }
        JsonNode state = this.jsonSupport.readTree(context.currentStateJson());
        JsonNode taskProgress = state.path("taskProgress");
        JsonNode rules = jsonSupport.readTree(context.scenarioRulesJson());
        JsonNode demoKeywords = rules.path("demoKeywords");
        if (demoKeywords.isObject() && !demoKeywords.isEmpty()) {
            return proposeConfiguredScenario(taskProgress, demoKeywords, context.inputText());
        }
        if (taskProgress.has("ordered") || taskProgress.has("paid")) {
            return this.proposeRestaurant(taskProgress, context.inputText());
        }
        if (taskProgress.has("receivedKey")) {
            return this.proposeHotel(taskProgress, context.inputText());
        }
        return buildProposal(context.inputText(), jsonSupport.objectNode(), jsonSupport.objectNode(),
                jsonSupport.objectNode(), "Please continue the conversation to reach your goal.", "in_progress");
    }

    private Proposal proposeConfiguredScenario(JsonNode taskProgress, JsonNode keywords, String input) {
        ObjectNode progress = jsonSupport.objectNode();
        String lower = input.toLowerCase(Locale.ROOT);
        boolean complete = true;
        var tasks = keywords.fields();
        while (tasks.hasNext()) {
            var task = tasks.next();
            String key = task.getKey();
            if (taskProgress.path(key).asBoolean(false)) {
                continue;
            }
            boolean matched = false;
            for (JsonNode word : task.getValue()) {
                String phrase = word.asText("").strip().toLowerCase(Locale.ROOT);
                if (!phrase.isEmpty() && lower.contains(phrase)) {
                    matched = true;
                    progress.put(key, true);
                    break;
                }
            }
            complete &= matched;
        }
        String reply = complete ? "Great. You have completed the task."
                : "Thanks. What else can you say to complete the task?";
        return buildProposal(input, jsonSupport.objectNode(), progress, jsonSupport.objectNode(), reply,
                complete ? "ready_to_complete" : "in_progress");
    }

    private Proposal proposeHotel(JsonNode taskProgress, String rawInput) {
        String presentation;
        boolean greeted = taskProgress.path("greeted").asBoolean(false);
        boolean providedName = taskProgress.path("providedName").asBoolean(false);
        boolean providedId = taskProgress.path("providedId").asBoolean(false);
        boolean receivedKey = taskProgress.path("receivedKey").asBoolean(false);
        String input = rawInput == null ? "" : rawInput.trim();
        String lower = input.toLowerCase(Locale.ROOT);
        ObjectNode effects = this.jsonSupport.objectNode();
        ObjectNode progressDelta = this.jsonSupport.objectNode();
        ObjectNode factsDelta = this.jsonSupport.objectNode();
        String completionStatus = "in_progress";
        if (!greeted && MockProposalProvider.matchesAny(lower, "hello", "hi", "good morning", "good afternoon", "check in", "check-in", "checking in", "help")) {
            progressDelta.put("greeted", true);
            presentation = "Certainly. Welcome to the Grand Hotel. May I have the name on the reservation?";
        } else if (greeted && !providedName && MockProposalProvider.matchesAny(lower, "name", "reservation", "i'm", "i am", "under")) {
            progressDelta.put("providedName", true);
            String name = MockProposalProvider.extractName(input);
            if (name != null) {
                factsDelta.put("reservationName", name);
            }
            presentation = "Thank you. May I see your passport or ID, please?";
        } else if (providedName && !providedId && MockProposalProvider.matchesAny(lower, "passport", "id", "identification", "here", "document")) {
            progressDelta.put("providedId", true);
            progressDelta.put("receivedKey", true);
            completionStatus = "ready_to_complete";
            presentation = "Perfect. Your room is ready. Here is your key \u2014 room 1208. Enjoy your stay!";
        } else if (providedId && !receivedKey && MockProposalProvider.matchesAny(lower, "key", "room", "thank")) {
            progressDelta.put("receivedKey", true);
            completionStatus = "ready_to_complete";
            presentation = "You're all set. Have a wonderful stay at the Grand Hotel!";
        } else if (receivedKey) {
            completionStatus = "ready_to_complete";
            presentation = "Your check-in is complete. Is there anything else I can help you with?";
        } else {
            presentation = !greeted ? "Hello! Are you here to check in today?" : (!providedName ? "Could you tell me the name on the reservation?" : (!providedId ? "Please show your passport or ID to continue." : "Your room key is ready whenever you are."));
        }
        return this.buildProposal(input, effects, progressDelta, factsDelta, presentation, completionStatus);
    }

    private Proposal proposeRestaurant(JsonNode taskProgress, String rawInput) {
        String presentation;
        boolean greeted = taskProgress.path("greeted").asBoolean(false);
        boolean ordered = taskProgress.path("ordered").asBoolean(false);
        boolean paid = taskProgress.path("paid").asBoolean(false);
        String input = rawInput == null ? "" : rawInput.trim();
        String lower = input.toLowerCase(Locale.ROOT);
        ObjectNode effects = this.jsonSupport.objectNode();
        ObjectNode progressDelta = this.jsonSupport.objectNode();
        ObjectNode factsDelta = this.jsonSupport.objectNode();
        String completionStatus = "in_progress";
        if (!greeted && MockProposalProvider.matchesAny(lower, "hello", "hi", "table", "seat", "menu", "help")) {
            progressDelta.put("greeted", true);
            presentation = "Welcome to Bella Pasta! Here is the menu. What would you like to order?";
        } else if (greeted && !ordered && MockProposalProvider.matchesAny(lower, "order", "pasta", "pizza", "salad", "soup", "I'd like", "i would like", "i'll have", "can i have", "get me")) {
            progressDelta.put("ordered", true);
            factsDelta.put("orderedItem", MockProposalProvider.summarizeOrder(input));
            presentation = "Great choice. Anything to drink? When you're ready, I can bring the bill.";
        } else if (ordered && !paid && MockProposalProvider.matchesAny(lower, "bill", "check", "pay", "card", "cash", "thank")) {
            progressDelta.put("paid", true);
            completionStatus = "ready_to_complete";
            presentation = "Here is your bill. Thank you for dining with us \u2014 have a lovely day!";
        } else if (paid) {
            completionStatus = "ready_to_complete";
            presentation = "You're all set. Thanks again for visiting Bella Pasta!";
        } else {
            presentation = !greeted ? "Hi there! Would you like a table for one?" : (!ordered ? "What would you like to order today?" : "Shall I bring the bill when you're ready?");
        }
        return this.buildProposal(input, effects, progressDelta, factsDelta, presentation, completionStatus);
    }

    private Proposal buildProposal(String input, ObjectNode effects, ObjectNode progressDelta, ObjectNode factsDelta, String presentation, String completionStatus) {
        effects.set("taskProgress", (JsonNode)progressDelta);
        if (!factsDelta.isEmpty()) {
            effects.set("facts", (JsonNode)factsDelta);
        }
        effects.put("completionStatus", completionStatus);
        ObjectNode hint = this.jsonSupport.objectNode();
        if (!(input.isBlank() || input.endsWith("please") || input.endsWith("please."))) {
            hint.put("original", input);
            hint.put("suggestion", input.replaceAll("[.?!]?$", "") + ", please.");
        }
        String hintsJson = hint.isEmpty() ? "[]" : this.jsonSupport.write(List.of(hint));
        return new Proposal(presentation, this.jsonSupport.write(effects), hintsJson);
    }

    private static String summarizeOrder(String input) {
        String trimmed = input.trim();
        return trimmed.length() > 80 ? trimmed.substring(0, 80) : trimmed;
    }

    private static boolean matchesAny(String lower, String ... keywords) {
        for (String keyword : keywords) {
            if (!lower.contains(keyword)) continue;
            return true;
        }
        return false;
    }

    private static String extractName(String input) {
        Matcher matcher = NAME_PATTERN.matcher(input);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
}

