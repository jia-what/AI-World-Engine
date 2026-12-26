package com.aiworldengine.modules.prep.application;

import com.aiworldengine.modules.admin.application.AdminLogs;
import com.aiworldengine.modules.prep.infrastructure.PrepMapper;
import com.aiworldengine.modules.prep.infrastructure.PrepMapper.Scenario;
import com.aiworldengine.modules.prep.infrastructure.PrepMapper.StoredItem;
import com.aiworldengine.modules.runtime.domain.DialogueLevel;
import com.aiworldengine.modules.vocabulary.application.VocabularyService;
import com.aiworldengine.shared.error.BusinessException;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Material a learner reads before the conversation. It belongs to the scenario, not to a scenario version,
 * so fixing a typo does not interrupt practices that are in progress.
 */
@Service
public class PrepService {
    private static final int MAX_ITEMS_PER_KIND = 20;
    private static final long NOBODY = 0;
    private static final Map<String, String> KIND_NAMES = Map.of("word", "词汇", "sentence", "句型", "culture", "文化提示");
    private final PrepMapper mapper;

    private final AdminLogs logs;

    public PrepService(PrepMapper mapper, AdminLogs logs) {
        this.logs = logs;
        this.mapper = mapper;
    }

    /**
     * What content, meaning and note hold depends on the kind. See {@link #clean}.
     *
     * @param band difficulties the entry is for, see {@link DialogueLevel#band()}; null for all of them
     */
    public record Item(
            @NotNull(message = "素材类型无效")
            @Pattern(regexp = "word|sentence|culture", message = "素材类型无效") String kind,
            String content, String meaning, String note,
            @Pattern(regexp = "basic|middle|high", message = "素材的难度无效") String band
    ) {
    }

    public record LearnerView(long scenarioId, String title, String goal, List<StoredItem> items) {
    }

    public record AdminView(long scenarioId, String title, int revision, List<Item> items) {
    }

    /** @param level only what suits this difficulty, or null for everything */
    public LearnerView forLearner(long user, long scenarioId, String level) {
        Scenario scenario = mapper.scenario(scenarioId);
        if (scenario == null || !"published".equals(scenario.publishStatus())
                || scenario.ownerId() != null && scenario.ownerId() != user) {
            throw new BusinessException("NOT_FOUND", "情景不存在或未发布");
        }
        return new LearnerView(scenario.id(), scenario.title(), scenario.goal(), mapper.items(scenarioId, user).stream()
                .filter(item -> level == null || item.band() == null || item.band().equals(DialogueLevel.of(level).band())).toList());
    }

    public AdminView forAdmin(long scenarioId) {
        Scenario scenario = mapper.scenario(scenarioId);
        if (scenario == null) {
            throw notFound();
        }
        return new AdminView(scenario.id(), scenario.title(), currentRevision(scenarioId),
                mapper.items(scenarioId, NOBODY).stream()
                        .map(item -> new Item(item.kind(), item.content(), item.meaning(), item.note(), item.band())).toList());
    }

    /** Replaces the whole list, so its order is exactly the order the administrator sees. */
    @Transactional
    public AdminView save(long scenarioId, int revision, List<Item> drafts) {
        List<Item> items = cleanAll(drafts);
        if (mapper.lockScenario(scenarioId) == null) {
            throw notFound();
        }
        if (mapper.scenario(scenarioId).ownerId() != null) {
            throw new BusinessException("SCENARIO_PRIVATE", "学习者自建的情景只能查看和下架");
        }
        if (currentRevision(scenarioId) != revision) {
            throw new BusinessException("CONFLICT", "预习素材已变更，请重新打开再编辑");
        }
        store(scenarioId, revision + 1, items);
        AdminView saved = forAdmin(scenarioId);
        logs.write(AdminLogs.Action.SCENARIO_PREP, saved.title(), items.size() + " 条素材");
        return saved;
    }

    /** @param items already checked, see {@link #usable} */
    @Transactional
    public void store(long scenarioId, int revision, List<Item> items) {
        mapper.saveRevision(scenarioId, revision);
        mapper.clearItems(scenarioId);
        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            mapper.addItem(scenarioId, i + 1, item.kind(), item.content(), item.meaning(), item.note(), item.band());
        }
    }

    private int currentRevision(long scenarioId) {
        Integer revision = mapper.revision(scenarioId);
        return revision == null ? 0 : revision;
    }

    /** Keeps what passes the usual checks. For generated material, where one bad entry should not lose the rest. */
    public static List<Item> usable(List<Item> drafts) {
        List<Item> kept = new ArrayList<>();
        for (Item draft : drafts) {
            if (draft.kind() == null || !KIND_NAMES.containsKey(draft.kind())) {
                continue;
            }
            // Without a known band the entry is simply shown at every difficulty.
            boolean banded = draft.band() != null && DialogueLevel.BANDS.contains(draft.band());
            kept.add(new Item(draft.kind(), draft.content(), draft.meaning(), draft.note(), banded ? draft.band() : null));
            try {
                cleanAll(kept);
            } catch (BusinessException ex) {
                kept.remove(kept.size() - 1);
            }
        }
        return kept;
    }

    private static List<Item> cleanAll(List<Item> drafts) {
        List<Item> items = new ArrayList<>();
        Map<String, Integer> counts = new HashMap<>();
        Set<String> words = new HashSet<>();
        for (Item draft : drafts) {
            String name = KIND_NAMES.get(draft.kind());
            int number = counts.merge(draft.kind(), 1, Integer::sum);
            String place = "第 " + number + " 条" + name;
            if (number > MAX_ITEMS_PER_KIND) {
                throw invalid("每类素材最多 " + MAX_ITEMS_PER_KIND + " 条");
            }
            Item item = clean(draft, place);
            if ("word".equals(item.kind()) && !words.add(item.content().toLowerCase(Locale.ROOT))) {
                throw invalid(place + "和前面的重复");
            }
            items.add(item);
        }
        return items;
    }

    private static Item clean(Item draft, String place) {
        return switch (draft.kind()) {
            // Same limits as the word list, so a learner can always save the word.
            case "word" -> {
                String word = VocabularyService.clean(required(draft.content(), 64, place + "的英文"));
                if (!word.matches(VocabularyService.WORD_PATTERN)) {
                    throw invalid(place + "只能包含英文字母、空格、连字符和撇号");
                }
                yield new Item("word", word, required(draft.meaning(), 200, place + "的释义"),
                        optional(draft.note(), 500, place + "的例句"), draft.band());
            }
            case "sentence" -> new Item("sentence", required(draft.content(), 300, place + "的英文"),
                    required(draft.meaning(), 200, place + "的中文"), optional(draft.note(), 500, place + "的用法说明"),
                    draft.band());
            default -> new Item("culture", required(draft.content(), 100, place + "的标题"), null,
                    required(draft.note(), 500, place + "的内容"), draft.band());
        };
    }

    private static String required(String text, int max, String name) {
        String value = optional(text, max, name);
        if (value == null) {
            throw invalid("请填写" + name);
        }
        return value;
    }

    private static String optional(String text, int max, String name) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String value = text.strip();
        if (value.length() > max) {
            throw invalid(name + "不能超过 " + max + " 个字符");
        }
        return value;
    }

    private static BusinessException invalid(String message) {
        return new BusinessException("VALIDATION_ERROR", message);
    }

    private static BusinessException notFound() {
        return new BusinessException("NOT_FOUND", "情景不存在");
    }
}
