package com.aiworldengine.shared.error;

import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(value={BusinessException.class})
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException ex, HttpServletRequest request) {
        String requestId = this.requestId(request);
        HttpStatus status = switch (ex.getCode()) {
            case "EMAIL_ALREADY_IN_USE", "SCENARIO_VERSION_CHANGED" -> HttpStatus.CONFLICT;
            case "AI_DAILY_LIMIT", "PASSWORD_LOCKED", "CODE_TOO_SOON", "CODE_TOO_MANY" -> HttpStatus.TOO_MANY_REQUESTS;
            case "SERVICE_UNAVAILABLE" -> HttpStatus.SERVICE_UNAVAILABLE;
            default -> HttpStatus.BAD_REQUEST;
        };
        return ResponseEntity.status(status).body(ApiResponse.fail(ex.getCode(), ex.getMessage(), requestId));
    }

    @ExceptionHandler(value={MethodArgumentNotValidException.class})
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream().map(DefaultMessageSourceResolvable::getDefaultMessage).collect(Collectors.joining("; "));
        return ResponseEntity.badRequest().body(ApiResponse.fail("VALIDATION_ERROR", message, this.requestId(request)));
    }

    @ExceptionHandler(value={ConstraintViolationException.class})
    public ResponseEntity<ApiResponse<Void>> handleConstraint(ConstraintViolationException ex, HttpServletRequest request) {
        return ResponseEntity.badRequest().body(ApiResponse.fail("VALIDATION_ERROR", ex.getMessage(), this.requestId(request)));
    }

    /** Constraints on single parameters, such as the filters of a list */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiResponse<Void>> handleParameters(HandlerMethodValidationException ex, HttpServletRequest request) {
        String message = ex.getAllErrors().stream().map(MessageSourceResolvable::getDefaultMessage).collect(Collectors.joining("; "));
        return ResponseEntity.badRequest().body(ApiResponse.fail("VALIDATION_ERROR", message, requestId(request)));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleBigFile(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        return ResponseEntity.badRequest().body(ApiResponse.fail("VALIDATION_ERROR", "文件太大，最多 2 MB", requestId(request)));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestPartException.class, MissingServletRequestParameterException.class, MultipartException.class})
    public ResponseEntity<ApiResponse<Void>> handleMalformedRequest(Exception ex, HttpServletRequest request) {
        return ResponseEntity.badRequest().body(ApiResponse.fail("VALIDATION_ERROR", "请求格式不正确", requestId(request)));
    }

    @ExceptionHandler(value={BadCredentialsException.class})
    public ResponseEntity<ApiResponse<Void>> handleBadCredentials(RuntimeException ex, HttpServletRequest request) {
        return ResponseEntity.status((HttpStatusCode)HttpStatus.UNAUTHORIZED).body(ApiResponse.fail("UNAUTHORIZED", "\u7528\u6237\u540d\u6216\u5bc6\u7801\u9519\u8bef", this.requestId(request)));
    }

    @ExceptionHandler(value={AccessDeniedException.class})
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return ResponseEntity.status((HttpStatusCode)HttpStatus.FORBIDDEN).body(ApiResponse.fail("FORBIDDEN", "\u65e0\u6743\u8bbf\u95ee\u8be5\u8d44\u6e90", this.requestId(request)));
    }

    @ExceptionHandler(value={Exception.class})
    public ResponseEntity<ApiResponse<Void>> handleUnknown(Exception ex, HttpServletRequest request) {
        String requestId = this.requestId(request);
        log.error("Unhandled error requestId={}", (Object)requestId, (Object)ex);
        return ResponseEntity.status((HttpStatusCode)HttpStatus.INTERNAL_SERVER_ERROR).body(ApiResponse.fail("INTERNAL_ERROR", "\u670d\u52a1\u5668\u5185\u90e8\u9519\u8bef", requestId));
    }

    private String requestId(HttpServletRequest request) {
        Object existing = request.getAttribute("requestId");
        if (existing != null) {
            return existing.toString();
        }
        return UUID.randomUUID().toString().replace("-", "");
    }
}

