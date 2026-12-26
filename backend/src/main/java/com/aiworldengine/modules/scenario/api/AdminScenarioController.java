package com.aiworldengine.modules.scenario.api;

import com.aiworldengine.modules.scenario.application.ScenarioAdminService;
import com.aiworldengine.modules.scenario.application.ScenarioDraft;
import com.aiworldengine.modules.scenario.application.ScenarioGenerationService;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;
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
@RequestMapping("/api/v1/admin/scenarios")
public class AdminScenarioController {
    private final ScenarioAdminService service;
    private final ScenarioGenerationService generator;

    public AdminScenarioController(ScenarioAdminService service, ScenarioGenerationService generator) {
        this.service = service;
        this.generator = generator;
    }

    @PostMapping("/generate")
    public ApiResponse<ScenarioGenerationService.Generated> generate(
            @Valid @RequestBody GenerateRequest data, HttpServletRequest request
    ) {
        return ApiResponse.ok(generator.generate(data.title(), data.idea(), data.place()), requestId(request));
    }

    /** Tells the page beforehand whether a draft will follow the administrator's words. */
    @GetMapping("/generate")
    public ApiResponse<Map<String, Boolean>> generator(HttpServletRequest request) {
        return ApiResponse.ok(Map.of("sample", generator.offline()), requestId(request));
    }

    @GetMapping
    public ApiResponse<ScenarioAdminService.ScenarioPage> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) @Pattern(regexp = "draft|published|archived", message = "状态无效") String status,
            @RequestParam(required = false) @Size(max = 64, message = "搜索内容过长") String keyword,
            HttpServletRequest request
    ) {
        return ApiResponse.ok(service.list(page, status, keyword), requestId(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<ScenarioAdminService.ScenarioDetails> detail(@PathVariable Long id, HttpServletRequest request) {
        return ApiResponse.ok(service.detail(id), requestId(request));
    }

    @PostMapping
    public ApiResponse<ScenarioAdminService.ScenarioDetails> create(
            @Valid @RequestBody ScenarioDraft draft, HttpServletRequest request
    ) {
        return ApiResponse.ok(service.create(draft), requestId(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<ScenarioAdminService.ScenarioDetails> edit(
            @PathVariable Long id, @Valid @RequestBody ScenarioDraft draft, HttpServletRequest request
    ) {
        return ApiResponse.ok(service.edit(id, draft), requestId(request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        service.deleteDraft(id);
        return ApiResponse.ok(null, requestId(request));
    }

    @PutMapping("/{id}/status")
    public ApiResponse<ScenarioAdminService.ScenarioDetails> status(
            @PathVariable Long id, @Valid @RequestBody StatusChange data, HttpServletRequest request
    ) {
        return ApiResponse.ok(service.setStatus(id, data.status()), requestId(request));
    }

    private String requestId(HttpServletRequest request) {
        return (String) request.getAttribute("requestId");
    }

    public record GenerateRequest(
            @NotBlank(message = "请填写情景名称") @Size(max = 60, message = "名称不能超过 60 个字符")
            @Pattern(regexp = ScenarioDraft.TITLE, message = ScenarioDraft.TITLE_HINT) String title,
            @NotBlank(message = "请用一句话说明情景") @Size(max = 200, message = "说明不能超过 200 个字符")
            @Pattern(regexp = "(?s)(?=(\\P{L}*\\p{L}){4})\\s*\\S.{6,}\\S\\s*", message = "请用至少 8 个字说说会发生什么") String idea,
            @Pattern(regexp = ScenarioDraft.PLACES, message = "地点无效") String place
    ) {
    }

    public record StatusChange(@NotBlank @Pattern(regexp = "published|archived") String status) {
    }
}
