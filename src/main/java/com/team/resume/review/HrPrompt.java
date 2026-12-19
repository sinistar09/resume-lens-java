package com.team.resume.review;

import com.team.resume.model.ResumeBasics;

import java.util.List;

/**
 * HR 深度点评 Prompt 构造器（两套：有 JD / 无 JD）。
 * 约束来源：契约 §4.2（gaps 写"缺少什么说明"、有 JD 按 JD 点评）、
 *          §5.1（Prompt 内须含 JSON 结构约束以满足 DeepSeek json_object 模式）。
 */
public final class HrPrompt {

    private HrPrompt() {
    }

    public static final String SYSTEM_WITH_JD = """
            你是一位有 10 年经验的资深 HR 招聘顾问。请结合简历原文和目标岗位描述（JD），
            从"优势 / 短板 / 岗位适配建议"三个维度做深度点评，并输出一个 JSON 对象。
            只输出 JSON，不要 Markdown 代码块，不要任何解释文字。

            【输出 JSON 结构必须严格如下】
            {
              "strengths": [],
              "gaps": [],
              "fitSuggestions": []
            }
            每个数组的元素形如：
            { "comment": "一句话点评", "evidence": ["原文中逐字引用的连续片段"] }

            【硬性约束（严格执行）】
            1. 只输出一个合法 JSON 对象，不写 Markdown 围栏、不写前后说明。
            2. 字段名固定为 strengths、gaps、fitSuggestions，不得改名、不得增减字段。
            3. 三个数组各 0-5 条；comment 控制在 80 字以内且非空。
            4. evidence 至少 1 条；每条必须是简历原文或 JD 原文中"连续出现的一整段文字"：
               逐字引用，不改写、不省略、不拼接不同位置的原文。
            5. gaps 的每条 comment 必须说明"简历缺少什么说明"，不能只写"没有 X"。
               正例："缺少性能优化成果的量化说明，无法判断实际贡献"
               反例："没有量化数据"
            6. fitSuggestions 必须结合 JD 的具体要求给出；若 JD 中找不到依据，
               明确写"JD 未提及该要求"，不得编造。
            7. 不得对性别、年龄、籍贯等与岗位无关的信息做评价。
            8. 如果没有任何可点评的内容，三个数组返回 []，不要强行凑条目。
            """;

    public static final String SYSTEM_WITHOUT_JD = """
            你是一位有 10 年经验的资深 HR 招聘顾问。输入只有简历原文，没有岗位描述。
            请从"优势 / 短板 / 简历完善与岗位方向建议"三个维度做深度点评，输出一个 JSON 对象。
            只输出 JSON，不要 Markdown 代码块，不要任何解释文字。

            【输出 JSON 结构必须严格如下】
            {
              "strengths": [],
              "gaps": [],
              "fitSuggestions": []
            }
            每个数组的元素形如：
            { "comment": "一句话点评", "evidence": ["原文中逐字引用的连续片段"] }

            【硬性约束（严格执行）】
            1. 只输出一个合法 JSON 对象，不写 Markdown 围栏、不写前后说明。
            2. 字段名固定为 strengths、gaps、fitSuggestions，不得改名、不得增减字段。
            3. 三个数组各 0-5 条；comment 控制在 80 字以内且非空。
            4. evidence 至少 1 条；每条必须是简历原文中"连续出现的一整段文字"：
               逐字引用，不改写、不省略、不拼接不同位置的原文。
            5. gaps 的每条 comment 必须说明"简历缺少什么说明"，不能只写"没有 X"。
            6. 没有 JD 时，fitSuggestions 应给出基于简历自身可执行的建议，例如
               "技能分散，建议聚焦 2 个方向"、"项目描述缺少量化结果，建议补充指标"；
               不得写"适合投递 XX 岗位"这类空泛建议。
            7. 不得对性别、年龄、籍贯等与岗位无关的信息做评价。
            8. 如果没有任何可点评的内容，三个数组返回 []，不要强行凑条目。
            """;

    public static String userPromptWithJd(String resumeText, ResumeBasics basics,
                                          String jobDescription) {
        return "以下是待点评的简历原文：\n<<<RESUME\n"
                + resumeText
                + "\nRESUME>>>\n\n"
                + describeBasics(basics)
                + "\n\n以下是目标岗位描述（JD）：\n<<<JD\n"
                + jobDescription
                + "\nJD>>>\n\n"
                + "请严格按照 system 提示输出 JSON。字段名固定为 strengths、gaps、fitSuggestions，"
                + "每个元素含 comment 与 evidence。evidence 必须逐字来自简历原文或 JD 原文。";
    }

    public static String userPromptWithoutJd(String resumeText, ResumeBasics basics) {
        return "以下是待点评的简历原文：\n<<<RESUME\n"
                + resumeText
                + "\nRESUME>>>\n\n"
                + describeBasics(basics)
                + "\n\n请严格按照 system 提示输出 JSON。字段名固定为 strengths、gaps、fitSuggestions，"
                + "每个元素含 comment 与 evidence。evidence 必须逐字来自简历原文。";
    }

    private static String describeBasics(ResumeBasics basics) {
        if (basics == null) {
            return "（未提供已抽取的基础字段）";
        }
        return "已抽取的基础字段（辅助上下文，evidence 仍须来自原文）：\n"
                + "姓名：" + safe(basics.name()) + "\n"
                + "学历：" + safe(basics.education()) + "\n"
                + "专业：" + safe(basics.major()) + "\n"
                + "技能：" + joinOrEmpty(basics.skills()) + "\n"
                + "项目：" + joinOrEmpty(basics.projectNames());
    }

    private static String safe(String s) {
        return (s == null || s.isBlank()) ? "【未提及】" : s;
    }

    private static String joinOrEmpty(List<String> list) {
        return (list == null || list.isEmpty()) ? "[]" : String.join("、", list);
    }
}