package com.aiworldengine.modules.admin.application;

import com.aiworldengine.modules.admin.infrastructure.AdminLogMapper;
import com.aiworldengine.shared.security.SecurityUtils;
import com.aiworldengine.shared.web.Paging;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

/**
 * What administrators changed. An entry is written in the transaction of the change itself, so there is never one
 * without the other. Nothing in the application changes or removes an entry.
 */
@Service
public class AdminLogs {
    private final AdminLogMapper mapper;

    public AdminLogs(AdminLogMapper mapper) {
        this.mapper = mapper;
    }

    /** The part before the first underscore is the group the list can be filtered by. */
    public enum Action {
        SCENARIO_CREATE, SCENARIO_EDIT, SCENARIO_PUBLISH, SCENARIO_ARCHIVE, SCENARIO_DELETE, SCENARIO_PREP,
        MAP_SAVE,
        QUESTION_CREATE, QUESTION_EDIT, QUESTION_STOP, QUESTION_USE, QUESTION_DELETE, QUESTION_IMPORT, QUESTION_EXPORT,
        NOTICE_CREATE, NOTICE_EDIT, NOTICE_DELETE,
        USER_DISABLE, USER_ENABLE, USER_EXPORT,
        SETTINGS_EDIT;

        String key() {
            return name().toLowerCase(Locale.ROOT).replaceFirst("_", ".");
        }
    }

    public record Page(List<AdminLogMapper.Entry> items, AdminLogMapper.Counts counts, int size) {
    }

    /** @param detail what a reader needs besides the target, or null */
    public void write(Action action, String target, String detail) {
        mapper.insert(SecurityUtils.currentUser().getUserId(), action.key(), cut(target, 200), cut(detail, 500));
    }

    public Page list(Paging paging, String group, String keyword) {
        String text = keyword == null || keyword.isBlank() ? null : keyword.strip();
        return new Page(mapper.list(group, text, paging.size(), paging.offset()), mapper.count(text), paging.size());
    }

    private static String cut(String text, int max) {
        return text == null || text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }
}
