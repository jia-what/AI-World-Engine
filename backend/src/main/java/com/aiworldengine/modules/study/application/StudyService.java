package com.aiworldengine.modules.study.application;

import com.aiworldengine.modules.instance.application.InstanceApplicationService;
import com.aiworldengine.modules.scenario.infrastructure.ScenarioMapper;
import com.aiworldengine.modules.study.infrastructure.StudyMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.aiworldengine.shared.security.SecurityUtils;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudyService {
    private final StudyMapper mapper;
    private final ScenarioMapper scenarios;
    private final InstanceApplicationService instances;
    private final JsonSupport json;

    public StudyService(StudyMapper mapper, ScenarioMapper scenarios, InstanceApplicationService instances,
                        JsonSupport json) {
        this.mapper = mapper;
        this.scenarios = scenarios;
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

    public record Step(int number, long scenarioId, String title, String goal, String status, Long instanceId,
                       boolean hasPrep, String place, List<Task> tasks) {}
    public record Task(String label, boolean done) {}
    public record PathView(String id, String title, String difficulty, boolean published, int revision,
                           List<Step> steps) {}

    /** Task names only: the other rules are not for learners. */
    private List<Task> tasks(StudyMapper.Row row, String status) {
        var progress = json.readTree("started".equals(status) ? row.progress() : null);
        var result = new ArrayList<Task>();
        for (var item : json.readTree(row.rules()).path("taskLabels")) {
            result.add(new Task(item.path("label").asText(),
                    "done".equals(status) || progress.path(item.path("key").asText()).asBoolean()));
        }
        return result;
    }

    private PathView assemble(List<StudyMapper.Row> rows) {
        var path = rows.get(0);
        var steps = new ArrayList<Step>();
        boolean locked = false;
        for (var row : rows) {
            String status = row.completedId() != null ? "done" : locked ? "locked" :
                    row.currentId() == null ? "ready" : "started";
            steps.add(new Step(row.stepNo(), row.scenarioId(), row.scenarioTitle(), row.goal(), status,
                    "done".equals(status) ? row.completedId() : "started".equals(status) ? row.currentId() : null,
                    row.hasPrep(), row.place(), tasks(row, status)));
            if (row.completedId() == null) locked = true;
        }
        return new PathView(path.id(), path.title(), path.difficulty(), path.published(), path.revision(), steps);
    }

    public List<PathView> paths(boolean admin, String id) {
        return mapper.paths(SecurityUtils.currentUser().getUserId(), admin, id).stream()
                .collect(Collectors.groupingBy(StudyMapper.Row::id, LinkedHashMap::new, Collectors.toList()))
                .values().stream().filter(rows -> admin || rows.stream().allMatch(StudyMapper.Row::available))
                .map(this::assemble).toList();
    }

    @Transactional
    public long enter(String id, long scenarioId) {
        mapper.lockUser(SecurityUtils.currentUser().getUserId());
        mapper.lockPath(id);
        Step step = paths(false, id).stream().flatMap(path -> path.steps().stream())
                .filter(s -> s.scenarioId() == scenarioId).findFirst()
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "关卡已调整，请刷新路线"));
        if ("locked".equals(step.status())) {
            throw new BusinessException("VALIDATION_ERROR", "请先完成前面的关卡");
        }
        if (step.instanceId() != null) {
            if ("started".equals(step.status())) instances.resumeIfPaused(step.instanceId());
            return step.instanceId();
        }
        return ((Number) instances.create(scenarioId).get("instanceId")).longValue();
    }

    public record Draft(@NotBlank @Size(max=60) String title, @NotNull @Pattern(regexp="[ABC][12]") String difficulty,
                        boolean published, int revision,
                        @NotEmpty @Size(max=30) List<@NotNull @Positive Long> scenarioIds) {}

    @Transactional
    public String save(String id, Draft draft) {
        List<Long> ids = draft.scenarioIds();
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new BusinessException("VALIDATION_ERROR", "同一条路线不能重复使用情景");
        }
        if (id != null && !Objects.equals(mapper.lockPath(id), draft.revision())) {
            throw new BusinessException("CONFLICT", "路线已变更，请刷新");
        }
        for (long scenario : ids) {
            var bundle = scenarios.findCurrentVersionBundle(scenario);
            if (bundle == null || (draft.published() && !"published".equals(bundle.get("publishStatus")))) {
                throw new BusinessException("VALIDATION_ERROR", "发布前请确保所有关卡的情景均已上架");
            }
        }
        if (id == null) {
            id = UUID.randomUUID().toString();
            mapper.insertPath(id, draft.title().strip(), draft.difficulty(), draft.published());
        } else {
            mapper.updatePath(id, draft.title().strip(), draft.difficulty(), draft.published());
            mapper.clearSteps(id);
        }
        for (int i = 0; i < ids.size(); i++) mapper.addStep(id, i + 1, ids.get(i));
        return id;
    }
}
