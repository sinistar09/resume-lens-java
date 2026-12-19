package com.team.resume.review;

import com.team.resume.common.AnalysisException;
import com.team.resume.common.ErrorCode;
import com.team.resume.llm.EvidenceValidator;
import com.team.resume.llm.StructuredOutputInvoker;
import com.team.resume.model.HrReview;
import com.team.resume.model.ResumeBasics;
import com.team.resume.model.ReviewItem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DefaultHrReviewServiceTest {

    private static final String RESUME = """
            张伟
            男 | 1996年3月

            【教育背景】
            2014.09 - 2018.06  华中科技大学  计算机科学与技术  本科

            【项目经历】
            项目一：电商订单系统重构（2021.03 - 2021.12）
            使用 Spring Cloud Alibaba 拆分订单服务，响应时间从 800ms 降至 200ms
            """;

    private static final String JD = """
            岗位要求：
            1. 3年以上Java开发经验
            2. 熟练掌握 Spring Cloud
            3. 有微服务架构经验
            """;

    private static final ResumeBasics BASICS = new ResumeBasics(
            "张伟", "本科", "计算机科学与技术",
            List.of("Java", "Spring Cloud"),
            List.of("电商订单系统重构"),
            Map.of()
    );

    private static class FakeInvoker implements StructuredOutputInvoker {
        private final HrReview response;
        private final StringBuilder lastSystemPrompt = new StringBuilder();
        private final StringBuilder lastUserPrompt = new StringBuilder();
        private int calls = 0;

        FakeInvoker(HrReview response) {
            this.response = response;
        }

        @Override
        public <T> T invoke(String systemPrompt, String userPrompt, Class<T> type) {
            calls++;
            lastSystemPrompt.setLength(0);
            lastSystemPrompt.append(systemPrompt);
            lastUserPrompt.setLength(0);
            lastUserPrompt.append(userPrompt);
            if (type == HrReview.class) {
                return type.cast(response);
            }
            throw new IllegalStateException("unexpected type: " + type);
        }
    }

    private static class FakeEvidenceValidator implements EvidenceValidator {
        private final StringBuilder lastSource = new StringBuilder();

        @Override
        public ResumeBasics validateBasics(String text, ResumeBasics basics) {
            return basics;
        }

        @Override
        public List<ReviewItem> validateItems(String text, List<ReviewItem> items) {
            lastSource.setLength(0);
            lastSource.append(text);
            String normalizedText = text.replaceAll("\\s+", "");
            List<ReviewItem> out = new ArrayList<>(items.size());
            for (ReviewItem it : items) {
                List<String> kept = new ArrayList<>();
                if (it.evidence() != null) {
                    for (String q : it.evidence()) {
                        if (q == null || q.isBlank()) {
                            continue;
                        }
                        if (normalizedText.contains(q.replaceAll("\\s+", ""))) {
                            kept.add(q);
                        }
                    }
                }
                out.add(new ReviewItem(it.comment(), kept));
            }
            return out;
        }
    }

    @Test
    void empty_text_is_rejected() {
        FakeInvoker inv = new FakeInvoker(new HrReview(List.of(), List.of(), List.of()));
        DefaultHrReviewService svc = new DefaultHrReviewService(inv, new FakeEvidenceValidator());

        AnalysisException ex = assertThrows(AnalysisException.class,
                () -> svc.review("   ", BASICS, null));
        assertEquals(ErrorCode.EMPTY_TEXT, ex.code());
        assertEquals(0, inv.calls);
    }

    @Test
    void null_basics_is_illegal_argument() {
        DefaultHrReviewService svc = new DefaultHrReviewService(
                new FakeInvoker(new HrReview(List.of(), List.of(), List.of())),
                new FakeEvidenceValidator());

        assertThrows(IllegalArgumentException.class, () -> svc.review("张伟", null, null));
    }

    @Test
    void with_jd_keeps_supported_and_recover_comment_when_evidence_all_dropped() throws Exception {
        HrReview reply = new HrReview(
                List.of(
                        new ReviewItem("有微服务拆分经验",
                                List.of("使用 Spring Cloud Alibaba 拆分订单服务")),
                        new ReviewItem("仅编造引文但评论有效",
                                List.of("原文根本没有这句"))
                ),
                List.of(new ReviewItem("缺少对量化业务影响的说明",
                        List.of("响应时间从 800ms 降至 200ms"))),
                List.of(new ReviewItem("符合 JD 的 Spring Cloud 要求",
                        List.of("熟练掌握 Spring Cloud", "使用 Spring Cloud Alibaba 拆分订单服务")))
        );
        FakeInvoker inv = new FakeInvoker(reply);
        FakeEvidenceValidator val = new FakeEvidenceValidator();
        DefaultHrReviewService svc = new DefaultHrReviewService(inv, val);

        HrReview r = svc.review(RESUME, BASICS, JD);

        assertEquals(2, r.strengths().size());
        assertEquals("有微服务拆分经验", r.strengths().get(0).comment());
        assertEquals(1, r.strengths().get(0).evidence().size());
        assertEquals("仅编造引文但评论有效", r.strengths().get(1).comment());
        assertTrue(r.strengths().get(1).evidence().isEmpty());

        assertEquals(1, r.fitSuggestions().size());
        assertEquals(2, r.fitSuggestions().get(0).evidence().size());
        assertTrue(val.lastSource.toString().contains("3年以上Java开发经验"),
                "有 JD 时 evidence 校验源应包含 JD 原文");
    }

    @Test
    void comment_blank_item_is_dropped() throws Exception {
        HrReview reply = new HrReview(
                List.of(
                        new ReviewItem("  ", List.of("张伟")),
                        new ReviewItem("姓名清晰", List.of("张伟"))),
                List.of(),
                List.of());
        DefaultHrReviewService svc = new DefaultHrReviewService(
                new FakeInvoker(reply), new FakeEvidenceValidator());

        HrReview r = svc.review(RESUME, BASICS, null);

        assertEquals(1, r.strengths().size());
        assertEquals("姓名清晰", r.strengths().get(0).comment());
    }

    @Test
    void job_description_null_or_blank_goes_without_jd() throws Exception {
        FakeInvoker inv = new FakeInvoker(new HrReview(List.of(), List.of(), List.of()));
        DefaultHrReviewService svc = new DefaultHrReviewService(inv, new FakeEvidenceValidator());

        svc.review(RESUME, BASICS, null);
        assertFalse(inv.lastUserPrompt.toString().contains("<<<JD"));

        svc.review(RESUME, BASICS, "   ");
        assertFalse(inv.lastUserPrompt.toString().contains("<<<JD"));

        assertEquals(2, inv.calls);
    }

    @Test
    void raw_null_returns_empty_hrreview() throws Exception {
        DefaultHrReviewService svc = new DefaultHrReviewService(
                new FakeInvoker(null), new FakeEvidenceValidator());

        HrReview r = svc.review(RESUME, BASICS, null);

        assertNotNull(r);
        assertTrue(r.strengths().isEmpty());
        assertTrue(r.gaps().isEmpty());
        assertTrue(r.fitSuggestions().isEmpty());
    }
}