package com.team.resume.review;

import com.team.resume.common.AnalysisException;
import com.team.resume.common.ErrorCode;
import com.team.resume.llm.EvidenceValidator;
import com.team.resume.llm.StructuredOutputInvoker;
import com.team.resume.model.HrReview;
import com.team.resume.model.ResumeBasics;
import com.team.resume.model.ReviewItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * HR 深度点评默认实现（B）。
 *
 * 契约要点：
 *   §4.2 comment 非空；evidence 至少一条为佳
 *   §5.2 evidence 全丢的 item 保留 comment，evidence 变成 []
 *   §5.3 jobDescription 为 null 或 blank 走无 JD 分支
 */
@Service
public class DefaultHrReviewService implements HrReviewService {

    private static final Logger log = LoggerFactory.getLogger(DefaultHrReviewService.class);

    private final StructuredOutputInvoker invoker;
    private final EvidenceValidator evidenceValidator;

    public DefaultHrReviewService(StructuredOutputInvoker invoker,
                                  EvidenceValidator evidenceValidator) {
        this.invoker = invoker;
        this.evidenceValidator = evidenceValidator;
    }

    @Override
    public HrReview review(String text, ResumeBasics basics, String jobDescription)
            throws AnalysisException {

        if (text == null || text.isBlank()) {
            throw new AnalysisException(ErrorCode.EMPTY_TEXT, "简历文本为空");
        }
        if (basics == null) {
            throw new IllegalArgumentException("basics 不能为 null，请先调用 ResumeExtractionService.extract");
        }

        boolean hasJd = jobDescription != null && !jobDescription.isBlank();

        String systemPrompt = hasJd ? HrPrompt.SYSTEM_WITH_JD : HrPrompt.SYSTEM_WITHOUT_JD;
        String userPrompt = hasJd
                ? HrPrompt.userPromptWithJd(text, basics, jobDescription)
                : HrPrompt.userPromptWithoutJd(text, basics);

        HrReview raw = invoker.invoke(systemPrompt, userPrompt, HrReview.class);

        String evidenceSource = hasJd ? (text + "\n" + jobDescription) : text;
        return postProcess(raw, evidenceSource);
    }

    private HrReview postProcess(HrReview raw, String evidenceSource) {
        if (raw == null) {
            return new HrReview(List.of(), List.of(), List.of());
        }
        return new HrReview(
                sanitizeSection("strengths", raw.strengths(), evidenceSource),
                sanitizeSection("gaps", raw.gaps(), evidenceSource),
                sanitizeSection("fitSuggestions", raw.fitSuggestions(), evidenceSource)
        );
    }

    private List<ReviewItem> sanitizeSection(String section, List<ReviewItem> items,
                                             String evidenceSource) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }

        List<ReviewItem> nonBlank = new ArrayList<>(items.size());
        int droppedNoComment = 0;
        for (ReviewItem item : items) {
            if (item == null) {
                continue;
            }
            String comment = item.comment() == null ? "" : item.comment().trim();
            if (comment.isEmpty()) {
                droppedNoComment++;
                continue;
            }
            List<String> ev = item.evidence() == null ? List.of() : item.evidence();
            nonBlank.add(new ReviewItem(comment, ev));
        }
        if (droppedNoComment > 0) {
            log.warn("HR 点评 [{}]：{} 条 comment 为空，已丢弃", section, droppedNoComment);
        }
        if (nonBlank.isEmpty()) {
            return List.of();
        }

        List<ReviewItem> validated = evidenceValidator.validateItems(evidenceSource, nonBlank);
        if (validated == null) {
            return List.of();
        }

        int noEvidence = 0;
        for (ReviewItem item : validated) {
            if (item.evidence() == null || item.evidence().isEmpty()) {
                noEvidence++;
            }
        }
        if (noEvidence > 0) {
            log.warn("HR 点评 [{}]：{} 条无有效 evidence（保留 comment，evidence 为空）",
                    section, noEvidence);
        }

        return List.copyOf(validated);
    }
}