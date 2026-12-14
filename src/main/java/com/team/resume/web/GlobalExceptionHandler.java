package com.team.resume.web;

import com.team.resume.common.AnalysisException;
import com.team.resume.model.ErrorInfo;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.*;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(AnalysisException.class)
    ResponseEntity<ErrorInfo> analysis(AnalysisException failure) {
        int status = switch (failure.code()) {
            case ANALYSIS_NOT_FOUND -> 404;
            case REQUEST_TOO_LARGE -> 413;
            case MODEL_OUTPUT_INVALID -> 502;
            case MODEL_CALL_FAILED -> 503;
            case INTERNAL_ERROR -> 500;
            default -> 400;
        };
        return ResponseEntity.status(status).body(new ErrorInfo(failure.code().name(), failure.getMessage()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ErrorInfo> large() {
        return ResponseEntity.status(413).body(new ErrorInfo("REQUEST_TOO_LARGE", "上传请求过大"));
    }

    @ExceptionHandler({ServletRequestBindingException.class, MissingServletRequestPartException.class,
            MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class, MultipartException.class})
    ResponseEntity<ErrorInfo> invalid() {
        return ResponseEntity.badRequest().body(new ErrorInfo("INVALID_REQUEST", "请求参数缺失或格式错误"));
    }

    @ExceptionHandler(RuntimeException.class)
    ResponseEntity<ErrorInfo> unexpected() {
        return ResponseEntity.internalServerError().body(new ErrorInfo("INTERNAL_ERROR", "处理失败"));
    }
}
