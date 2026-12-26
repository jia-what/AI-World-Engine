package com.aiworldengine.modules.notice.application;

import com.aiworldengine.modules.admin.application.AdminLogs;
import com.aiworldengine.modules.notice.infrastructure.NoticeMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.aiworldengine.shared.web.Paging;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Notices from the administrators. The text is kept as blocks and spans instead of HTML: a page builds its elements
 * from them, so nothing in a notice can ever run as code.
 */
@Service
public class NoticeService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final int MAX_LETTERS = 2000;
    private final NoticeMapper mapper;
    private final AdminLogs logs;
    private final JsonSupport json;

    public NoticeService(NoticeMapper mapper, AdminLogs logs, JsonSupport json) {
        this.mapper = mapper;
        this.logs = logs;
        this.json = json;
    }

    /** @param link null for plain words */
    public record Span(
            @NotNull(message = "公告内容无效") String text, boolean bold,
            @Size(max = 500, message = "链接过长")
            @Pattern(regexp = "https?://[^\\s<>\"]+", message = "链接要以 http:// 或 https:// 开头") String link) {
    }

    /** p: paragraph, h: heading, ul and ol: one point of a list. Neighbouring points belong together. */
    public record Block(
            @NotNull(message = "公告内容无效") @Pattern(regexp = "p|h|ul|ol", message = "公告内容无效") String kind,
            @NotNull(message = "公告内容无效") @Size(max = 100, message = "一段里的格式太多了")
            List<@NotNull(message = "公告内容无效") @Valid Span> spans) {
        String text() {
            return String.join("", spans.stream().map(Span::text).toList());
        }
    }

    public record Draft(
            @NotBlank(message = "请填写公告标题") @Size(max = 40, message = "标题最多 40 个字") String title,
            @NotNull(message = "请填写公告内容") @Size(max = 80, message = "公告最多 80 段")
            List<@NotNull(message = "公告内容无效") @Valid Block> body,
            boolean pinned, @NotNull(message = "请选择开始时间") LocalDateTime startsAt, LocalDateTime endsAt) {
    }

    /** @param state showing, waiting or ended */
    public record Managed(long id, String title, JsonNode body, boolean pinned, LocalDateTime startsAt,
                          LocalDateTime endsAt, LocalDateTime createdAt, int readers, String state) {
    }

    public record Page(List<Managed> items, NoticeMapper.Counts counts, int size) {
    }

    public record Shown(long id, String title, JsonNode body, boolean pinned, LocalDateTime startsAt, boolean read) {
    }

    public Page list(Paging paging, String state, String keyword) {
        String text = keyword == null || keyword.isBlank() ? null : keyword.strip();
        LocalDateTime now = LocalDateTime.now(ZONE);
        return new Page(mapper.list(state, text, now, paging.size(), paging.offset()).stream().map(row -> new Managed(
                row.id(), row.title(), json.readTree(row.body()), row.pinned(), row.startsAt(), row.endsAt(), row.createdAt(),
                row.readers(), row.startsAt().isAfter(now) ? "waiting"
                : row.endsAt() != null && !row.endsAt().isAfter(now) ? "ended" : "showing")).toList(),
                mapper.count(text, now), paging.size());
    }

    @Transactional
    public long create(Draft draft) {
        Map<String, Object> row = row(draft);
        mapper.insert(row);
        logs.write(AdminLogs.Action.NOTICE_CREATE, draft.title().strip(), null);
        return ((Number) row.get("id")).longValue();
    }

    @Transactional
    public void edit(long id, Draft draft) {
        Map<String, Object> row = row(draft);
        String before = requireTitle(id);
        row.put("id", id);
        mapper.update(row);
        String title = draft.title().strip();
        logs.write(AdminLogs.Action.NOTICE_EDIT, title, before.equals(title) ? null : "原标题：" + before);
    }

    @Transactional
    public void delete(long id) {
        String title = requireTitle(id);
        mapper.deleteReads(id);
        mapper.delete(id);
        logs.write(AdminLogs.Action.NOTICE_DELETE, title, null);
    }

    public List<Shown> showing(long user) {
        return mapper.showing(user, LocalDateTime.now(ZONE)).stream().map(row -> new Shown(row.id(), row.title(),
                json.readTree(row.body()), row.pinned(), row.startsAt(), row.read())).toList();
    }

    public void read(long user, long id) {
        try {
            mapper.read(user, id);
        } catch (DuplicateKeyException twice) {
            // Two pages were open. It is read, which is all that matters.
        }
    }

    private String requireTitle(long id) {
        String title = mapper.lockTitle(id);
        if (title == null) {
            throw new BusinessException("NOT_FOUND", "公告不存在，可能已被删除");
        }
        return title;
    }

    private Map<String, Object> row(Draft draft) {
        if (draft.endsAt() != null && !draft.endsAt().isAfter(draft.startsAt())) {
            throw new BusinessException("VALIDATION_ERROR", "结束时间要晚于开始时间");
        }
        List<Block> body = draft.body().stream().filter(block -> !block.text().isBlank()).toList();
        if (body.isEmpty()) {
            throw new BusinessException("VALIDATION_ERROR", "请填写公告内容");
        }
        if (body.stream().mapToInt(block -> block.text().length()).sum() > MAX_LETTERS) {
            throw new BusinessException("VALIDATION_ERROR", "公告内容最多 " + MAX_LETTERS + " 个字");
        }
        Map<String, Object> row = new HashMap<>();
        row.put("title", draft.title().strip());
        row.put("body", json.write(body));
        row.put("pinned", draft.pinned());
        row.put("startsAt", draft.startsAt());
        row.put("endsAt", draft.endsAt());
        return row;
    }
}
