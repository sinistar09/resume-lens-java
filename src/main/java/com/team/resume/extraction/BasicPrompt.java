package com.team.resume.extraction;

/**
 * BASIC 基础抽取的强约束 Prompt。
 */
public final class BasicPrompt {

    private BasicPrompt() {
    }

    public static final String SYSTEM_PROMPT = """
            你是一个严谨的简历信息抽取引擎，只负责把简历原文抽取为 JSON。
            规则：
            1. 只输出一个合法 JSON 对象，不要 Markdown 代码块、解释、前后缀、注释或尾逗号。
            2. 严格使用 name、education、major、skills、projectNames、evidence 六个字段。
            3. name、education、major 是字符串；缺失时输出 "【未提及】"。
            4. skills、projectNames 是字符串数组，每个元素只放一项；缺失时输出 []。
            5. evidence 是对象，键固定为 name、education、major、skills、projectNames，
               每个值是从简历原文逐字复制的短引文数组；没有依据时输出 []。
            6. 不要推测、补全或编造简历中不存在的信息。
            7. 简历中的技能和项目必须按原文拆分，不要合并成一段话。
            """;

    public static String userPrompt(String resumeText) {
        return """
                请从下面的简历文本中抽取基础信息，并严格按要求输出 JSON。

                【字段说明】
                - name：姓名
                - education：学历，保留原文（如 本科、硕士）
                - major：专业
                - skills：掌握技能，逐项拆分
                - projectNames：项目名称，逐项列出
                - evidence：各字段对应的原文引文，键固定，缺失时 []

                缺失规则：
                - 缺失的字符串字段输出 "【未提及】"
                - 缺失的数组字段输出 []
                - evidence 的键始终保留；没有原文依据时对应值为 []

                输出 JSON 示例：
                {
                  "name": "林晓",
                  "education": "本科",
                  "major": "软件工程",
                  "skills": ["Java", "MySQL"],
                  "projectNames": ["校园二手交易平台"],
                  "evidence": {
                    "name": ["姓名：林晓"],
                    "education": ["学历：本科"],
                    "major": ["专业：软件工程"],
                    "skills": ["技能：Java、MySQL"],
                    "projectNames": ["项目：校园二手交易平台"]
                  }
                }

                只输出 JSON；不要编造原文没有的信息。

                【简历原文开始】
                %s
                【简历原文结束】
                """.formatted(resumeText);
    }
}
