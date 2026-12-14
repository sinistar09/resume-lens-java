package com.team.resume.analysis;

import com.team.resume.common.*;
import com.team.resume.extraction.ResumeExtractionService;
import com.team.resume.model.*;
import com.team.resume.review.HrReviewService;
import com.team.resume.validation.InputValidator;
import org.springframework.core.io.InputStreamSource;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public record AnalysisService(Optional<ResumeExtractionService> extraction, Optional<HrReviewService> review,
                              InputValidator validator, AnalysisResultStore store) {
    public record Upload(String name, InputStreamSource source) {}

    public AnalysisResponse paste(AnalysisMode mode, String text, String job) {
        String description = validator.job(mode, job);
        var item = analyze(mode, "粘贴文本", validator.text(text, true), description);
        return save(mode, List.of(item));
    }

    public AnalysisResponse batch(AnalysisMode mode, List<Upload> files, String job) {
        validator.count(files.size());
        String description = validator.job(mode, job);
        List<AnalysisItem> items = new ArrayList<>();
        for (Upload file : files) {
            try {
                items.add(analyze(mode, file.name(), validator.file(file.name(), file.source()), description));
            } catch (RuntimeException failure) {
                ErrorInfo error = failure instanceof AnalysisException known
                        ? new ErrorInfo(known.code().name(), known.getMessage())
                        : new ErrorInfo("INTERNAL_ERROR", "分析失败");
                items.add(new AnalysisItem(file.name(), AnalysisStatus.FAILED, null, null, error));
            }
        }
        return save(mode, List.copyOf(items));
    }

    private AnalysisResponse save(AnalysisMode mode, List<AnalysisItem> items) {
        return store.save(new AnalysisResponse(UUID.randomUUID().toString(), mode, items));
    }

    private AnalysisItem analyze(AnalysisMode mode, String source, String text, String job) {
        var basics = extraction.orElseThrow(() -> unavailable("基础提取")).extract(text);
        var hr = mode == AnalysisMode.HR ? review.orElseThrow(() -> unavailable("HR 点评")).review(text, basics, job) : null;
        if (basics == null || (mode == AnalysisMode.HR && hr == null)) {
            throw new AnalysisException(ErrorCode.MODEL_OUTPUT_INVALID, "模型未返回结果");
        }
        return new AnalysisItem(source, AnalysisStatus.SUCCESS, basics, hr, null);
    }

    private AnalysisException unavailable(String service) {
        return new AnalysisException(ErrorCode.MODEL_CALL_FAILED, service + "服务尚未接入");
    }
}
