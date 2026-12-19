package com.team.resume.llm;

import com.team.resume.model.ResumeBasics;
import com.team.resume.model.ReviewItem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultEvidenceValidatorTest {

    private final DefaultEvidenceValidator validator = new DefaultEvidenceValidator();

    private static final String TEXT = """
            姓名：林晓
            学历：本科
            专业：软件工程
            技能：Java、MySQL
            项目：校园二手交易平台
            """;

    @Test
    void normalizesMissingFieldsAndDropsUnsupportedEvidence() {
        ResumeBasics raw = new ResumeBasics(
                " 林晓 ",
                null,
                "软件工程",
                List.of("Java", "MySQL", " "),
                null,
                Map.of(
                        "name", List.of("姓名: 林晓"),
                        "education", List.of("学历：本科"),
                        "major", List.of("专业：软件工程"),
                        "skills", List.of("技能：Java、MySQL", "编造的引文"),
                        "projectNames", List.of("项目：校园二手交易平台")
                )
        );

        ResumeBasics result = validator.validateBasics(TEXT, raw);

        assertEquals("林晓", result.name());
        assertEquals("【未提及】", result.education());
        assertEquals("软件工程", result.major());
        assertEquals(List.of("Java", "MySQL"), result.skills());
        assertEquals(List.of(), result.projectNames());

        assertEquals(List.of("姓名: 林晓"), result.evidence().get("name"));
        assertEquals(List.of(), result.evidence().get("education"));
        assertEquals(List.of("专业：软件工程"), result.evidence().get("major"));
        assertEquals(List.of("技能：Java、MySQL"), result.evidence().get("skills"));
        assertEquals(List.of(), result.evidence().get("projectNames"));
        assertEquals(5, result.evidence().size());
    }

    @Test
    void validatesReviewEvidenceAndKeepsComments() {
        List<ReviewItem> items = List.of(
                new ReviewItem("具备 Java 技能", List.of("技能：Java、MySQL", "不存在的引文")),
                new ReviewItem("缺少实习经历", List.of("   "))
        );

        List<ReviewItem> result = validator.validateItems(TEXT, items);

        assertEquals(2, result.size());
        assertEquals("具备 Java 技能", result.get(0).comment());
        assertEquals(List.of("技能：Java、MySQL"), result.get(0).evidence());
        assertEquals("缺少实习经历", result.get(1).comment());
        assertTrue(result.get(1).evidence().isEmpty());
    }

    @Test
    void normalizesScalarAndListSentinels() {
        ResumeBasics raw = new ResumeBasics(
                "未提及", "未知", "  ",
                List.of("【未提及】"), List.of(""),
                Map.of("name", List.of("姓名：林晓"))
        );

        ResumeBasics result = validator.validateBasics(TEXT, raw);

        assertEquals("【未提及】", result.name());
        assertEquals("【未提及】", result.education());
        assertEquals("【未提及】", result.major());
        assertEquals(List.of(), result.skills());
        assertEquals(List.of(), result.projectNames());
        assertTrue(result.evidence().get("name").isEmpty());
    }
}
