package com.aiworldengine.modules.scenario.application;

import com.aiworldengine.modules.runtime.domain.DialogueLevel;
import com.aiworldengine.modules.scenario.application.ScenarioDraft.Task;
import com.aiworldengine.shared.json.JsonSupport;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Translates between the plain fields an administrator edits and the JSON columns the runtime reads. */
final class ScenarioRules {
    private static final int KEYWORDS_PER_TASK = 5;
    /** Say nothing about the task, so they are no use as offline keywords. */
    private static final Set<String> FILLERS = Set.of("would", "like", "could", "please", "have", "this", "that", "with",
            "your", "from", "about", "what", "where", "when", "there", "here", "they", "them", "want", "need", "some",
            "just", "very", "much", "then", "than", "were", "been", "will", "shall", "should", "really", "hello");

    private final JsonSupport json;

    ScenarioRules(JsonSupport json) {
        this.json = json;
    }

    /** The JSON columns of one version. */
    record Stored(String rules, String initialState, String completionRules) {
    }

    /** @param previous the version being replaced, or null. Settings without a field in the editor are kept from it. */
    Stored store(ScenarioDraft draft, Stored previous) {
        ObjectNode rules = previous == null ? newRules() : object(previous.rules());
        ObjectNode state = object(previous == null ? null : previous.initialState());
        ObjectNode completion = object(previous == null ? null : previous.completionRules());
        JsonNode oldExamples = rules.path("taskExamples").deepCopy();
        JsonNode oldKeywords = rules.path("demoKeywords").deepCopy();
        JsonNode oldProgress = state.path("taskProgress").deepCopy();

        ObjectNode progress = json.objectNode();
        ObjectNode keywords = json.objectNode();
        ArrayNode labels = rules.putArray("taskLabels");
        ObjectNode descriptions = rules.putObject("taskDescriptions");
        ObjectNode examples = rules.putObject("taskExamples");
        ArrayNode required = completion.putArray("requiredFlags");
        List<String> keys = keys(draft.tasks());
        for (int i = 0; i < keys.size(); i++) {
            String key = keys.get(i);
            Task task = draft.tasks().get(i);
            progress.put(key, false);
            labels.addObject().put("key", key).put("label", task.label().strip());
            descriptions.put(key, task.description().strip());
            examples.put(key, task.example().strip());
            if (task.optional()) {
                continue;
            }
            required.add(key);
            boolean unchanged = oldExamples.path(key).asText().equals(task.example().strip());
            JsonNode kept = oldKeywords.path(key);
            keywords.set(key, unchanged && !kept.isEmpty() ? kept : keywords(task.example()));
        }
        // The two oldest scenarios have a script of their own in offline mode, which keywords would switch off.
        boolean scripted = previous != null && oldKeywords.isMissingNode() && sameNames(oldProgress, progress);
        if (!scripted) {
            rules.set("demoKeywords", keywords);
        }

        ObjectNode openings = rules.putObject("openings");
        for (String band : DialogueLevel.BANDS) {
            String line = draft.openings().get(band);
            if (line != null && !line.isBlank()) {
                openings.put(band, line.strip());
            }
        }
        rules.remove(List.of("boundary", "surprises"));
        if (draft.boundary() != null && !draft.boundary().isBlank()) {
            rules.put("boundary", draft.boundary().strip());
        }
        if (draft.surprises() != null && !draft.surprises().isEmpty()) {
            ArrayNode surprises = rules.putArray("surprises");
            draft.surprises().forEach(text -> surprises.add(text.strip()));
        }

        state.set("taskProgress", progress);
        if (!state.path("facts").isObject()) {
            state.putObject("facts");
        }
        state.put("completionStatus", "in_progress");
        if (!completion.has("maxExtraTurns")) {
            completion.put("maxExtraTurns", 2);
        }
        return new Stored(json.write(rules), json.write(state), json.write(completion));
    }

    List<Task> tasks(Stored stored) {
        JsonNode rules = json.readTree(stored.rules());
        Map<String, String> labels = new LinkedHashMap<>();
        rules.path("taskLabels").forEach(item -> labels.put(item.path("key").asText(), item.path("label").asText()));
        JsonNode progress = json.readTree(stored.initialState()).path("taskProgress");
        labels.keySet().removeIf(key -> !progress.has(key));
        progress.fieldNames().forEachRemaining(key -> labels.putIfAbsent(key, key));
        Set<String> required = new HashSet<>();
        json.readTree(stored.completionRules()).path("requiredFlags").forEach(key -> required.add(key.asText()));
        List<Task> tasks = new ArrayList<>();
        labels.forEach((key, label) -> tasks.add(new Task(key, label,
                rules.path("taskDescriptions").path(key).asText(label), rules.path("taskExamples").path(key).asText(""),
                !required.contains(key))));
        return tasks;
    }

    /** Older versions have a single opening line. It counts for the band of the suggested difficulty. */
    Map<String, String> openings(Stored stored, String difficulty, String openingText) {
        JsonNode lines = json.readTree(stored.rules()).path("openings");
        Map<String, String> openings = new LinkedHashMap<>();
        for (String band : DialogueLevel.BANDS) {
            if (lines.path(band).isTextual()) {
                openings.put(band, lines.path(band).asText());
            }
        }
        openings.putIfAbsent(DialogueLevel.of(difficulty).band(), openingText);
        return openings;
    }

    String boundary(Stored stored) {
        return json.readTree(stored.rules()).path("boundary").asText("");
    }

    List<String> surprises(Stored stored) {
        List<String> surprises = new ArrayList<>();
        json.readTree(stored.rules()).path("surprises").forEach(item -> surprises.add(item.asText()));
        return surprises;
    }

    private ObjectNode newRules() {
        ObjectNode rules = json.objectNode().put("language", "en").put("mustStayInRole", true);
        rules.putArray("forbiddenTopics").add("politics").add("violence");
        return rules;
    }

    private ObjectNode object(String text) {
        return json.readTree(text) instanceof ObjectNode object ? object : json.objectNode();
    }

    /** A task keeps its key for as long as it exists. New ones get a free key. */
    private static List<String> keys(List<Task> tasks) {
        Set<String> used = new HashSet<>();
        List<String> keys = new ArrayList<>();
        for (Task task : tasks) {
            boolean usable = task.key() != null && task.key().matches("[A-Za-z][A-Za-z0-9_]{0,63}") && used.add(task.key());
            keys.add(usable ? task.key() : null);
        }
        for (int i = 0; i < keys.size(); i++) {
            for (int number = i + 1; keys.get(i) == null; number++) {
                if (used.add("task" + number)) {
                    keys.set(i, "task" + number);
                }
            }
        }
        return keys;
    }

    /** What offline mode listens for: the telling words of the example. */
    private ArrayNode keywords(String example) {
        ArrayNode words = json.mapper().createArrayNode();
        Arrays.stream(example.toLowerCase(Locale.ROOT).split("[^a-z]+"))
                .filter(word -> word.length() > 3 && !FILLERS.contains(word)).distinct().limit(KEYWORDS_PER_TASK)
                .forEach(words::add);
        return words.isEmpty() ? words.add(example.strip().toLowerCase(Locale.ROOT).replaceAll("[.!?]+$", "")) : words;
    }

    private static boolean sameNames(JsonNode left, JsonNode right) {
        Set<String> names = new HashSet<>();
        left.fieldNames().forEachRemaining(names::add);
        Set<String> others = new HashSet<>();
        right.fieldNames().forEachRemaining(others::add);
        return names.equals(others);
    }
}
