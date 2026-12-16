package com.team.resume.review;

import com.team.resume.model.ResumeBasics;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HrPromptTest {

    private static final ResumeBasics BASICS = new ResumeBasics(
            "张伟", "本科", "计算机科学与技术",
            List.of("Java", "Spring Boot"),
            List.of("电商订单系统重构"),
            Map.of()
    );

    @Test
    void system_prompts_contain_json_keyword() {
        assertTrue(HrPrompt.SYSTEM_WITH_JD.contains("JSON"));
        assertTrue(HrPrompt.SYSTEM_WITHOUT_JD.contains("JSON"));
    }

    @Test
    void system_prompts_freeze_three_field_names() {
        for (String p : new String[]{HrPrompt.SYSTEM_WITH_JD, HrPrompt.SYSTEM_WITHOUT_JD}) {
            assertTrue(p.contains("strengths"));
            assertTrue(p.contains("gaps"));
            assertTrue(p.contains("fitSuggestions"));
            assertTrue(p.contains("comment"));
            assertTrue(p.contains("evidence"));
        }
    }

    @Test
    void system_prompts_require_gap_to_explain_what_is_missing() {
        for (String p : new String[]{HrPrompt.SYSTEM_WITH_JD, HrPrompt.SYSTEM_WITHOUT_JD}) {
            assertTrue(p.contains("简历缺少什么说明"));
        }
    }

    @Test
    void system_prompts_forbid_irrelevant_personal_judgement() {
        for (String p : new String[]{HrPrompt.SYSTEM_WITH_JD, HrPrompt.SYSTEM_WITHOUT_JD}) {
            assertTrue(p.contains("性别"));
            assertTrue(p.contains("年龄"));
            assertTrue(p.contains("籍贯"));
        }
    }

    @Test
    void user_prompt_with_jd_contains_both_texts() {
        String prompt = HrPrompt.userPromptWithJd(
                "张伟的简历原文", BASICS, "岗位要求：3年以上Java");
        assertTrue(prompt.contains("张伟的简历原文"));
        assertTrue(prompt.contains("岗位要求：3年以上Java"));
        assertTrue(prompt.contains("<<<RESUME"));
        assertTrue(prompt.contains("<<<JD"));
        assertTrue(prompt.contains("张伟"));
    }

    @Test
    void user_prompt_without_jd_has_no_jd_block() {
        String prompt = HrPrompt.userPromptWithoutJd("张伟的简历原文", BASICS);
        assertTrue(prompt.contains("<<<RESUME"));
        assertFalse(prompt.contains("<<<JD"));
    }

    @Test
    void describeBasics_handles_null_fields() {
        ResumeBasics partial = new ResumeBasics(null, null, "软件工程",
                null, List.of(), null);
        String prompt = HrPrompt.userPromptWithoutJd("某简历", partial);
        assertTrue(prompt.contains("【未提及】"));
    }
}