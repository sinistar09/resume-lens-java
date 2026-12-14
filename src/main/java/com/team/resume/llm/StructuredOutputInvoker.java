package com.team.resume.llm;

import com.team.resume.common.AnalysisException;

public interface StructuredOutputInvoker {
    <T> T invoke(String systemPrompt, String userPrompt, Class<T> type) throws AnalysisException;
}
