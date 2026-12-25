package com.aiworldengine.modules.user.application;

import com.aiworldengine.modules.user.infrastructure.UserMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.security.SecurityUtils;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserAccountService {
    private static final int PAGE_SIZE = 20;
    private final UserMapper mapper;

    public UserAccountService(UserMapper mapper) {
        this.mapper = mapper;
    }

    public UserMapper.Profile profile() {
        UserMapper.Profile profile = mapper.findProfile(SecurityUtils.currentUser().getUserId());
        if (profile == null) {
            throw new BusinessException("NOT_FOUND", "账号不存在");
        }
        return profile;
    }

    @Transactional
    public UserMapper.Profile updateEmail(String email) {
        Long userId = SecurityUtils.currentUser().getUserId();
        String normalized = email == null || email.isBlank() ? null : email.strip();
        try {
            mapper.updateEmail(userId, normalized);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("EMAIL_ALREADY_IN_USE", "该邮箱已被其他账号使用");
        }
        return profile();
    }

    public AccountsPage accounts(int page) {
        if (page < 1) {
            throw new BusinessException("VALIDATION_ERROR", "页码必须为正整数");
        }
        List<UserMapper.AccountSummary> rows = mapper.listAccounts(PAGE_SIZE + 1, (page - 1L) * PAGE_SIZE);
        boolean hasMore = rows.size() > PAGE_SIZE;
        return new AccountsPage(hasMore ? List.copyOf(rows.subList(0, PAGE_SIZE)) : rows, hasMore);
    }

    /** Takes effect with the account's next request, because every request checks the current status. */
    public void changeStatus(Long userId, String status) {
        // The caller is an active administrator, so forbidding this keeps at least one of them.
        if (userId.equals(SecurityUtils.currentUser().getUserId())) {
            throw new BusinessException("OWN_ACCOUNT", "不能修改自己的账号状态");
        }
        if (mapper.findStatus(userId) == null) {
            throw new BusinessException("NOT_FOUND", "账号不存在");
        }
        mapper.setStatus(userId, status);
    }

    public record AccountsPage(List<UserMapper.AccountSummary> items, boolean hasMore) {
    }
}
