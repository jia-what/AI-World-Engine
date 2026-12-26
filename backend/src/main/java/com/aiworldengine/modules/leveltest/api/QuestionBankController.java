package com.aiworldengine.modules.leveltest.api;

import com.aiworldengine.modules.leveltest.application.QuestionBankService;
import com.aiworldengine.modules.leveltest.application.QuestionBankService.Unit;
import com.aiworldengine.modules.leveltest.application.QuestionWorkbook;
import com.aiworldengine.shared.web.ApiResponse;
import com.aiworldengine.shared.web.ExcelFile;
import com.aiworldengine.shared.web.Paging;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** The service checks each unit, because the rules depend on its kind. */
@RestController
@RequestMapping("/api/v1/admin/questions")
public class QuestionBankController {
    private static final int PAGE_SIZE = 12;
    private static final String REF = "/{ref:[qp]\\d{1,18}}";
    private static final String LEVELS = "A1|A2|B1|B2|C1";
    private static final String KINDS = "use|cloze|notice|dialogue";
    private final QuestionBankService service;

    public QuestionBankController(QuestionBankService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<QuestionBankService.Page> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) @Pattern(regexp = LEVELS, message = "难度无效") String level,
            @RequestParam(required = false) @Pattern(regexp = KINDS, message = "题型无效") String kind,
            @RequestParam(required = false) @Pattern(regexp = "active|stopped", message = "筛选条件无效") String filter,
            @RequestParam(required = false) @Size(max = 64, message = "搜索内容过长") String keyword, HttpServletRequest request) {
        return ApiResponse.ok(service.list(new Paging(page, PAGE_SIZE), level, kind, active(filter), keyword), requestId(request));
    }

    @PostMapping
    public ApiResponse<Void> create(@RequestBody Unit unit, HttpServletRequest request) {
        service.create(unit);
        return ApiResponse.ok(null, requestId(request));
    }

    /** Answers true when the unit had been used, so that a new one took its place. */
    @PutMapping(REF)
    public ApiResponse<Boolean> edit(@PathVariable String ref, @RequestBody Unit unit, HttpServletRequest request) {
        return ApiResponse.ok(service.edit(ref, unit), requestId(request));
    }

    @PutMapping(REF + "/active")
    public ApiResponse<Void> setActive(@PathVariable String ref, @Valid @RequestBody Use body, HttpServletRequest request) {
        service.setActive(ref, body.active());
        return ApiResponse.ok(null, requestId(request));
    }

    @DeleteMapping(REF)
    public ApiResponse<Void> delete(@PathVariable String ref, HttpServletRequest request) {
        service.delete(ref);
        return ApiResponse.ok(null, requestId(request));
    }

    @GetMapping("/template")
    public ResponseEntity<byte[]> template() {
        return ExcelFile.download("题库导入模板.xlsx", QuestionWorkbook.template());
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) @Pattern(regexp = LEVELS, message = "难度无效") String level,
            @RequestParam(required = false) @Pattern(regexp = KINDS, message = "题型无效") String kind,
            @RequestParam(required = false) @Pattern(regexp = "active|stopped", message = "筛选条件无效") String filter,
            @RequestParam(required = false) @Size(max = 64, message = "搜索内容过长") String keyword) {
        return ExcelFile.download("水平测试题库-" + LocalDate.now() + ".xlsx", QuestionWorkbook.write(
                service.export(level, kind, active(filter), keyword).stream()
                        .map(unit -> new Unit(unit.kind(), unit.level(), unit.body(), unit.questions())).toList()));
    }

    /** @param save false to only check the file */
    @PostMapping("/import")
    public ApiResponse<QuestionBankService.Checked> load(@RequestParam MultipartFile file, @RequestParam boolean save,
                                                         HttpServletRequest request) throws IOException {
        try (InputStream content = file.getInputStream()) {
            return ApiResponse.ok(service.importAll(QuestionWorkbook.read(content), save), requestId(request));
        }
    }

    public record Use(@NotNull(message = "请选择启用或停用") Boolean active) {
    }

    private static Boolean active(String filter) {
        return filter == null ? null : filter.equals("active");
    }

    private static String requestId(HttpServletRequest request) {
        return (String) request.getAttribute("requestId");
    }
}
