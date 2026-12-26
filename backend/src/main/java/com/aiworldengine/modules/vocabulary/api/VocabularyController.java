package com.aiworldengine.modules.vocabulary.api;

import com.aiworldengine.modules.vocabulary.application.VocabularyService;
import com.aiworldengine.shared.security.SecurityUtils;
import com.aiworldengine.shared.web.ApiResponse;
import com.aiworldengine.shared.web.Paging;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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
@RequestMapping("/api/v1/vocabulary")
public class VocabularyController {
    private final VocabularyService service;

    public VocabularyController(VocabularyService service) {
        this.service = service;
    }

    public record WordRequest(
            @NotBlank(message = "请填写单词") @Size(max = 64, message = "单词或短语不超过 64 个字符")
            @Pattern(regexp = VocabularyService.WORD_PATTERN, message = "单词或短语只能包含英文字母、空格、连字符和撇号")
            String word,
            @NotBlank(message = "请填写释义") @Size(max = 200, message = "释义不超过 200 个字符") String meaning,
            @Size(max = 500, message = "例句不超过 500 个字符") String example
    ) {
    }

    @GetMapping
    public ApiResponse<VocabularyService.WordPage> list(
            @RequestParam(defaultValue = "") String keyword, @RequestParam(defaultValue = "all") String filter,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        return ApiResponse.ok(service.list(user(), keyword, filter, new Paging(page, size)), requestId(request));
    }

    @PostMapping
    public ApiResponse<Long> add(@Valid @RequestBody WordRequest body, HttpServletRequest request) {
        return ApiResponse.ok(service.add(user(), body.word(), body.meaning(), body.example()), requestId(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(
            @PathVariable long id, @Valid @RequestBody WordRequest body, HttpServletRequest request) {
        service.update(user(), id, body.word(), body.meaning(), body.example());
        return ApiResponse.ok(null, requestId(request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable long id, HttpServletRequest request) {
        service.delete(user(), id);
        return ApiResponse.ok(null, requestId(request));
    }

    private static long user() {
        return SecurityUtils.currentUser().getUserId();
    }

    private static String requestId(HttpServletRequest request) {
        return (String) request.getAttribute("requestId");
    }
}
