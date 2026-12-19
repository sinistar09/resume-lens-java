package com.team.resume.extraction;

import com.team.resume.common.AnalysisException;
import com.team.resume.common.ErrorCode;
import com.team.resume.llm.DefaultEvidenceValidator;
import com.team.resume.llm.StructuredOutputInvoker;
import com.team.resume.model.ResumeBasics;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultResumeExtractionServiceTest {

    @Test
    void extractsAndNormalizesThroughValidator() {
        StringBuilder capturedUserPrompt = new StringBuilder();
        StructuredOutputInvoker invoker = new StructuredOutputInvoker() {
            @Override
            public <T> T invoke(String systemPrompt, String userPrompt, Class<T> type) {
                capturedUserPrompt.append(userPrompt);
                return type.cast(new ResumeBasics(
                        "林晓", null, null, null, null, null));
            }
        };
        DefaultResumeExtractionService service =
                new DefaultResumeExtractionService(invoker, new DefaultEvidenceValidator());

        ResumeBasics result = service.extract("姓名：林晓\n专业：软件工程");

        assertEquals("林晓", result.name());
        assertEquals("【未提及】", result.education());
        assertEquals(List.of(), result.skills());
        assertEquals(List.of(), result.projectNames());
        assertTrue(capturedUserPrompt.toString().contains("简历原文"));
        assertTrue(capturedUserPrompt.toString().contains("姓名：林晓"));
    }

    @Test
    void rejectsBlankTextWithoutCallingModel() {
        boolean[] called = {false};
        StructuredOutputInvoker invoker = new StructuredOutputInvoker() {
            @Override
            public <T> T invoke(String systemPrompt, String userPrompt, Class<T> type) {
                called[0] = true;
                return null;
            }
        };
        DefaultResumeExtractionService service =
                new DefaultResumeExtractionService(invoker, new DefaultEvidenceValidator());

        AnalysisException failure = assertThrows(AnalysisException.class, () -> service.extract("  "));

        assertEquals(ErrorCode.EMPTY_TEXT, failure.code());
        assertFalse(called[0]);
    }
}
