package com.team.resume.extraction;

import com.team.resume.common.AnalysisException;
import com.team.resume.common.ErrorCode;
import com.team.resume.llm.EvidenceValidator;
import com.team.resume.llm.StructuredOutputInvoker;
import com.team.resume.model.ResumeBasics;
import org.springframework.stereotype.Service;

/**
 * BASIC 基础抽取服务：Prompt → 结构化输出 → 原文依据校验/缺失值归一化。
 */
@Service
public class DefaultResumeExtractionService implements ResumeExtractionService {

    private final StructuredOutputInvoker invoker;
    private final EvidenceValidator evidenceValidator;

    public DefaultResumeExtractionService(StructuredOutputInvoker invoker,
                                          EvidenceValidator evidenceValidator) {
        this.invoker = invoker;
        this.evidenceValidator = evidenceValidator;
    }

    @Override
    public ResumeBasics extract(String text) {
        if (text == null || text.isBlank()) {
            throw new AnalysisException(ErrorCode.EMPTY_TEXT, "简历内容为空");
        }
        ResumeBasics basics = invoker.invoke(
                BasicPrompt.SYSTEM_PROMPT,
                BasicPrompt.userPrompt(text),
                ResumeBasics.class);
        if (basics == null) {
            throw new AnalysisException(ErrorCode.MODEL_OUTPUT_INVALID, "模型未返回基础抽取结果");
        }
        return evidenceValidator.validateBasics(text, basics);
    }
}
