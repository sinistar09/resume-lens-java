package com.team.resume.analysis;

import com.team.resume.common.AnalysisException;
import com.team.resume.common.ErrorCode;
import com.team.resume.model.AnalysisResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.LinkedHashMap;

@Component
public class AnalysisResultStore {
    private final LinkedHashMap<String, AnalysisResponse> history = new LinkedHashMap<>();
    @Value("${resume.history-size}") private int capacity;

    public synchronized AnalysisResponse save(AnalysisResponse response) {
        history.put(response.analysisId(), response);
        if (history.size() > capacity) history.pollFirstEntry();
        return response;
    }

    public synchronized AnalysisResponse get(String id) {
        var result = history.get(id);
        if (result == null) throw new AnalysisException(ErrorCode.ANALYSIS_NOT_FOUND, "分析结果不存在或已过期");
        return result;
    }
}
