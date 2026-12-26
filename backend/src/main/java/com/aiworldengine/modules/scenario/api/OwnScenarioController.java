package com.aiworldengine.modules.scenario.api;

import com.aiworldengine.modules.scenario.application.OwnScenarioService;
import com.aiworldengine.modules.scenario.application.ScenarioDraft;
import com.aiworldengine.modules.scenario.infrastructure.OwnScenarioMapper;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Practising works as for every scenario, with POST /instances. */
@RestController
@RequestMapping("/api/v1/my/scenarios")
public class OwnScenarioController {
    private final OwnScenarioService service;

    public OwnScenarioController(OwnScenarioService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<OwnScenarioService.Shelf> list(HttpServletRequest request) {
        return ApiResponse.ok(service.shelf(), requestId(request));
    }

    @PostMapping
    public ApiResponse<OwnScenarioMapper.Own> create(@Valid @RequestBody Wish body, HttpServletRequest request) {
        return ApiResponse.ok(service.create(body.idea(), body.replaces()), requestId(request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable long id, HttpServletRequest request) {
        service.delete(id);
        return ApiResponse.ok(null, requestId(request));
    }

    /** @param replaces the scenario that this one is written instead of, or null */
    public record Wish(
            @NotBlank(message = "写一句话，说说想练什么") @Size(max = 200, message = "最多 200 个字")
            @Pattern(regexp = ScenarioDraft.IDEA, message = ScenarioDraft.IDEA_HINT) String idea, Long replaces) {
    }

    private static String requestId(HttpServletRequest request) {
        return (String) request.getAttribute("requestId");
    }
}
