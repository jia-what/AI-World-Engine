package com.aiworldengine.modules.study.application;

import com.aiworldengine.modules.admin.application.AdminLogs;
import com.aiworldengine.modules.instance.application.InstanceApplicationService;
import com.aiworldengine.modules.scenario.application.ScenarioApplicationService;
import com.aiworldengine.modules.study.infrastructure.StudyMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.aiworldengine.shared.security.SecurityUtils;
import com.aiworldengine.shared.store.ReadCache;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudyService {
    private final StudyMapper mapper;
    private final InstanceApplicationService instances;
    private final JsonSupport json;
    private final AdminLogs logs;
    private final ReadCache cache;

    public StudyService(StudyMapper mapper, InstanceApplicationService instances, JsonSupport json, AdminLogs logs,
                        ReadCache cache) {
        this.cache = cache;
        this.logs = logs;
        this.mapper = mapper;
        this.instances = instances;
        this.json = json;
    }

    public record CalendarView(LocalDate today, boolean checked, int streak, int total, List<LocalDate> monthDays) {}

    // Dates are unique and descending. An unclaimed day breaks a streak only at midnight.
    static CalendarView calendar(LocalDate today, List<LocalDate> dates) {
        boolean checked = !dates.isEmpty() && dates.get(0).equals(today);
        LocalDate end = checked ? today : today.minusDays(1);
        int streak = 0;
        while (streak < dates.size() && dates.get(streak).equals(end.minusDays(streak))) {
            streak++;
        }
        return new CalendarView(today, checked, streak, dates.size(),
                dates.stream().takeWhile(d -> !d.isBefore(today.withDayOfMonth(1))).toList());
    }

    @Transactional
    public CalendarView attendance(boolean submit) {
        long user = SecurityUtils.currentUser().getUserId();
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        if (submit) mapper.checkIn(user, today);
        return calendar(today, mapper.dates(user, today));
    }

    /** Every chapter has one island for each of them, in this order. */
    static final List<String> SEASONS = List.of("spring", "summer", "autumn", "winter");

    /**
     * @param number       place in the order of unlocking on this island; the islands of a chapter follow each other
     * @param plot         where the house stands on the island, 1 to 6 along the road
     * @param instanceId   the practice in progress, or the last passed one when the step is done
     * @param runningId    the practice in progress; a passed step may have one at another difficulty
     * @param level        the difficulty of the practice in progress
     * @param passedLevels the difficulties this scenario was passed at
     * @param focus        what it trains most: grammar, words or tone; null when nobody has decided
     * @param room         picture behind the conversation, null for the one of the building
     */
    public record Step(int number, int plot, long scenarioId, String title, String goal, String status, Long instanceId,
                       boolean hasPrep, String place, List<Task> tasks, Long runningId, String level,
                       List<String> passedLevels, String focus, String room) {}
    public record Task(String label, boolean done) {}
    public record Island(String season, String title, List<Step> steps) {}
    public record Chapter(long id, String title, List<Island> islands) {}

    /** Task names only: the other rules are not for learners. */
    private List<Task> tasks(StudyMapper.HouseRow row, String status) {
        var progress = json.readTree("started".equals(status) ? row.progress() : null);
        var result = new ArrayList<Task>();
        for (var item : json.readTree(row.rules()).path("taskLabels")) {
            result.add(new Task(item.path("label").asText(),
                    "done".equals(status) || progress.path(item.path("key").asText()).asBoolean()));
        }
        return result;
    }

    /** How many houses are open from the beginning on the first island of a chapter that has any. */
    private static final int OPEN_AT_FIRST = 2;

    /**
     * The houses of a chapter in order, from island to island. Each one opens when the house before it has been passed,
     * also when that one stands on the island before. A practice that was begun stays open wherever the house is moved to.
     */
    private List<List<Step>> steps(List<List<StudyMapper.HouseRow>> chapter) {
        var result = new ArrayList<List<Step>>();
        // Of the house before; the first houses do not need one.
        boolean passed = false;
        boolean begun = false;
        for (var rows : chapter) {
            var steps = new ArrayList<Step>();
            for (var row : rows) {
                boolean open = passed || !begun && steps.size() < OPEN_AT_FIRST;
                steps.add(step(row, steps.size() + 1, open));
                passed = row.completedId() != null;
            }
            begun |= !rows.isEmpty();
            result.add(steps);
        }
        return result;
    }

    private Step step(StudyMapper.HouseRow row, int number, boolean open) {
        String status = row.completedId() != null ? "done" : row.currentId() != null ? "started" : open ? "ready" : "locked";
        boolean running = row.currentId() != null && (row.completedId() == null || row.currentId() > row.completedId());
        return new Step(number, row.plot(), row.scenarioId(), row.title(), row.goal(), status,
                "done".equals(status) ? row.completedId() : row.currentId(),
                row.hasPrep(), row.place(), tasks(row, status),
                running ? row.currentId() : null, running ? row.level() : null,
                row.passedLevels() == null ? List.of() : Arrays.stream(row.passedLevels().split(",")).sorted().toList(),
                row.focus(), row.room());
    }

    private Collection<List<StudyMapper.IslandRow>> islandsByChapter() {
        return mapper.islands().stream().collect(Collectors.groupingBy(StudyMapper.IslandRow::chapterId,
                LinkedHashMap::new, Collectors.toList())).values();
    }

    /** The chapters a learner can travel to: the first one, and every other as soon as a house stands there. */
    @Transactional(readOnly = true)
    public List<Chapter> chapters() {
        var houses = mapper.houses(SecurityUtils.currentUser().getUserId()).stream()
                .collect(Collectors.groupingBy(StudyMapper.HouseRow::islandId));
        var result = new ArrayList<Chapter>();
        for (var rows : islandsByChapter()) {
            var steps = steps(rows.stream().map(row -> houses.getOrDefault(row.id(), List.of())).toList());
            var islands = IntStream.range(0, rows.size())
                    .mapToObj(i -> new Island(rows.get(i).season(), rows.get(i).title(), steps.get(i))).toList();
            if (result.isEmpty() || islands.stream().anyMatch(island -> !island.steps().isEmpty())) {
                result.add(new Chapter(rows.get(0).chapterId(), rows.get(0).chapterTitle(), islands));
            }
        }
        return result;
    }

    public record Entry(@Pattern(regexp = "A1|A2|B1|B2|C1", message = "难度只能是 A1 到 C1") String level) {}

    /**
     * Goes on with the practice in progress or starts one.
     *
     * @param level the difficulty the learner chose. Another one than that of the practice in progress ends it and
     *              starts again; without one a passed level opens its last conversation.
     */
    @Transactional
    public long enter(long scenarioId, String level) {
        mapper.lockUser(SecurityUtils.currentUser().getUserId());
        Step step = step(scenarioId).orElseThrow(() -> new BusinessException("NOT_FOUND", "关卡已调整，请刷新地图"));
        requireOpen(step);
        if ("done".equals(step.status()) && level == null) {
            return step.instanceId();
        }
        if (step.runningId() != null) {
            if (level == null || level.equals(step.level())) {
                instances.resumeIfPaused(step.runningId());
                return step.runningId();
            }
            instances.abandon(step.runningId());
        }
        return ((Number) instances.create(scenarioId, level).get("instanceId")).longValue();
    }

    /**
     * Starts a new conversation from outside of the map, which must not lead past a locked house. A scenario without a
     * place on the map is open to everybody.
     */
    @Transactional
    public Map<String, Object> practise(long scenarioId, String level) {
        step(scenarioId).ifPresent(StudyService::requireOpen);
        return instances.create(scenarioId, level);
    }

    private Optional<Step> step(long scenarioId) {
        return chapters().stream().flatMap(chapter -> chapter.islands().stream())
                .flatMap(island -> island.steps().stream()).filter(s -> s.scenarioId() == scenarioId).findFirst();
    }

    private static void requireOpen(Step step) {
        if ("locked".equals(step.status())) {
            throw new BusinessException("STEP_LOCKED", "这一关还没解锁，先通过它的上一关");
        }
    }

    /** @param open false while the scenario is taken down: learners do not see the house, but it keeps its plot */
    public record PlacedHouse(int plot, long scenarioId, String title, String place, boolean open) {}
    public record PlacedIsland(String season, String title, List<PlacedHouse> houses) {}
    public record PlacedChapter(long id, String title, List<PlacedIsland> islands) {}
    public record WholeMap(int revision, List<PlacedChapter> chapters, List<StudyMapper.WaitingRow> waiting) {}

    /** What the administrator arranges: all chapters, and the published scenarios that have no plot yet. */
    @Transactional(readOnly = true)
    public WholeMap wholeMap() {
        var houses = mapper.placed().stream().collect(Collectors.groupingBy(StudyMapper.PlacedRow::islandId,
                Collectors.mapping(row -> new PlacedHouse(row.plot(), row.scenarioId(), row.title(), row.place(), row.open()),
                        Collectors.toList())));
        var islands = islandsByChapter();
        var chapters = islands.stream().map(rows -> new PlacedChapter(rows.get(0).chapterId(), rows.get(0).chapterTitle(),
                rows.stream().map(row -> new PlacedIsland(row.season(), row.title(),
                        houses.getOrDefault(row.id(), List.of()))).toList())).toList();
        return new WholeMap(islands.stream().findFirst().map(rows -> rows.get(0).revision()).orElse(0),
                chapters, mapper.waiting());
    }

    private static final String NAME = "名字最多 8 个字";

    public record House(@Min(1) @Max(6) int plot, @Positive long scenarioId) {}
    public record IslandDraft(@NotBlank(message = "请给每座岛起个名字") @Size(max = 8, message = NAME) String title,
                              @NotNull @Size(max = 6) List<@NotNull @Valid House> houses) {}
    /** @param id null for a chapter that is opened now */
    public record ChapterDraft(Long id, @NotBlank(message = "请给每一章起个名字") @Size(max = 8, message = NAME) String title,
                               @NotNull @Size(min = 4, max = 4) List<@NotNull @Valid IslandDraft> islands) {}
    public record MapDraft(int revision, @NotEmpty @Size(max = 200) List<@NotNull @Valid ChapterDraft> chapters) {}

    /**
     * Saves the whole map at once: chapters in this order, their names, and where every house stands.
     * A chapter that is missing is given up; its houses are free again. All chapters carry the number of the last
     * save, so an arrangement made from an older map is refused.
     */
    @Transactional
    public WholeMap save(MapDraft draft) {
        var known = mapper.lockChapters();
        var ids = known.stream().map(StudyMapper.ChapterRow::id).collect(Collectors.toSet());
        var kept = draft.chapters().stream().map(ChapterDraft::id).filter(Objects::nonNull).toList();
        if ((known.isEmpty() ? 0 : known.get(0).revision()) != draft.revision() || !ids.containsAll(kept)) {
            throw new BusinessException("CONFLICT", "地图刚被改动过，请刷新后再摆");
        }
        check(draft.chapters(), kept);

        cache.drop(ScenarioApplicationService.PUBLISHED);
        mapper.clearPlaces();
        ids.removeAll(kept);
        for (long gone : ids) {
            mapper.deleteIslands(gone);
            mapper.deleteChapter(gone);
        }
        for (int i = 0; i < draft.chapters().size(); i++) {
            store(draft.chapters().get(i), i + 1, draft.revision() + 1);
        }
        long houses = draft.chapters().stream().flatMap(chapter -> chapter.islands().stream())
                .mapToLong(island -> island.houses().size()).sum();
        logs.write(AdminLogs.Action.MAP_SAVE, "大地图", draft.chapters().size() + " 章，" + houses + " 座房子");
        return wholeMap();
    }

    private void check(List<ChapterDraft> chapters, List<Long> kept) {
        var islands = chapters.stream().flatMap(chapter -> chapter.islands().stream()).toList();
        var scenarios = islands.stream().flatMap(island -> island.houses().stream()).map(House::scenarioId).toList();
        if (repeats(kept) || repeats(scenarios)
                || islands.stream().anyMatch(island -> repeats(island.houses().stream().map(House::plot).toList()))) {
            throw new BusinessException("VALIDATION_ERROR", "一座房子只能放一次，一块空地只能放一座房子");
        }
        if (repeats(chapters.stream().map(chapter -> chapter.title().strip()).toList())
                || repeats(islands.stream().map(island -> island.title().strip()).toList())) {
            throw new BusinessException("VALIDATION_ERROR", "有重复的名字，请换一个，方便学习者区分");
        }
        // A scenario taken down after it was placed may stay where it is.
        var allowed = mapper.placed().stream().map(StudyMapper.PlacedRow::scenarioId).collect(Collectors.toSet());
        mapper.waiting().forEach(row -> allowed.add(row.scenarioId()));
        if (!allowed.containsAll(scenarios)) {
            throw new BusinessException("VALIDATION_ERROR", "只能摆放已上架的情景");
        }
    }

    private static boolean repeats(List<?> values) {
        return new HashSet<>(values).size() < values.size();
    }

    private void store(ChapterDraft chapter, int position, int revision) {
        String title = chapter.title().strip();
        long id;
        if (chapter.id() == null) {
            var row = new HashMap<String, Object>(Map.of("title", title, "position", position, "revision", revision));
            mapper.insertChapter(row);
            id = ((Number) row.get("id")).longValue();
        } else {
            id = chapter.id();
            mapper.updateChapter(id, title, position, revision);
        }
        for (int i = 0; i < SEASONS.size(); i++) {
            String season = SEASONS.get(i);
            IslandDraft island = chapter.islands().get(i);
            if (chapter.id() == null) mapper.insertIsland(id, season, island.title().strip());
            else mapper.renameIsland(id, season, island.title().strip());
            for (House house : island.houses()) mapper.place(id, season, house.plot(), house.scenarioId());
        }
    }
}
