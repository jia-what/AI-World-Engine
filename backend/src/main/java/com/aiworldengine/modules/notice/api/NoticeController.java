package com.aiworldengine.modules.notice.api;

import com.aiworldengine.modules.notice.application.NoticeService;
import com.aiworldengine.shared.security.SecurityUtils;
import com.aiworldengine.shared.web.ApiResponse;
import com.aiworldengine.shared.web.Paging;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class NoticeController {
    private static final int PAGE_SIZE = 10;
    private final NoticeService service;

    public NoticeController(NoticeService service) {
        this.service = service;
    }

    @GetMapping("/notices")
    public ApiResponse<List<NoticeService.Shown>> showing(HttpServletRequest request) {
        return ApiResponse.ok(service.showing(SecurityUtils.currentUser().getUserId()), requestId(request));
    }

    @PostMapping("/notices/{id}/read")
    public ApiResponse<Void> read(@PathVariable long id, HttpServletRequest request) {
        service.read(SecurityUtils.currentUser().getUserId(), id);
        return ApiResponse.ok(null, requestId(request));
    }

    @GetMapping("/admin/notices")
    public ApiResponse<NoticeService.Page> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) @Pattern(regexp = "showing|waiting|ended", message = "筛选条件无效") String filter,
            @RequestParam(required = false) @Size(max = 64, message = "搜索内容过长") String keyword, HttpServletRequest request) {
        return ApiResponse.ok(service.list(new Paging(page, PAGE_SIZE), filter, keyword), requestId(request));
    }

    @PostMapping("/admin/notices")
    public ApiResponse<Long> create(@Valid @RequestBody NoticeService.Draft draft, HttpServletRequest request) {
        return ApiResponse.ok(service.create(draft), requestId(request));
    }

    @PutMapping("/admin/notices/{id}")
    public ApiResponse<Void> edit(@PathVariable long id, @Valid @RequestBody NoticeService.Draft draft, HttpServletRequest request) {
        service.edit(id, draft);
        return ApiResponse.ok(null, requestId(request));
    }

    @DeleteMapping("/admin/notices/{id}")
    public ApiResponse<Void> delete(@PathVariable long id, HttpServletRequest request) {
        service.delete(id);
        return ApiResponse.ok(null, requestId(request));
    }

    private static String requestId(HttpServletRequest request) {
        return (String) request.getAttribute("requestId");
    }
}
