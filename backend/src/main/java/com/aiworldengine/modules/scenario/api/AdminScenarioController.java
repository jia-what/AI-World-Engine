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
        return ApiResponse.ok(generator.generate(data.theme(), data.difficulty()), requestId(request));
    }

    @GetMapping
    public ApiResponse<ScenarioAdminService.ScenarioPage> list(
            @RequestParam(defaultValue = "1") int page, HttpServletRequest request
    ) {
        return ApiResponse.ok(service.list(page), requestId(request));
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
            @NotBlank(message = "请填写情景主题") @Size(max = 200, message = "主题不能超过 200 个字符") String theme,
            @NotBlank(message = "请选择难度") @Pattern(regexp = "A1|A2|B1|B2|C1|C2", message = "难度无效") String difficulty
    ) {
    }

    public record StatusChange(@NotBlank @Pattern(regexp = "published|archived") String status) {
    }
}
