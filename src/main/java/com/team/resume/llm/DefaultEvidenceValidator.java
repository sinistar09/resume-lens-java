package com.team.resume.llm;

import com.team.resume.common.AnalysisException;
import com.team.resume.common.ErrorCode;
import com.team.resume.model.ResumeBasics;
import com.team.resume.model.ReviewItem;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 原文依据校验：引文必须在提交的简历原文中出现（允许空白、全半角标点和英文大小写差异）。
 * 同时把缺失字段归一化为契约要求的字符串哨兵 / 空数组。
 */
@Component
public class DefaultEvidenceValidator implements EvidenceValidator {

    private static final String MISSING = "【未提及】";
    private static final List<String> EVIDENCE_KEYS =
            List.of("name", "education", "major", "skills", "projectNames");

    @Override
    public ResumeBasics validateBasics(String text, ResumeBasics basics) {
        if (basics == null) {
            throw new AnalysisException(ErrorCode.MODEL_OUTPUT_INVALID, "基础抽取结果为空");
        }

        String name = scalar(basics.name());
        String education = scalar(basics.education());
        String major = scalar(basics.major());
        List<String> skills = list(basics.skills());
        List<String> projectNames = list(basics.projectNames());

        Map<String, List<String>> source = basics.evidence() == null ? Map.of() : basics.evidence();
        Map<String, List<String>> evidence = new LinkedHashMap<>();
        for (String key : EVIDENCE_KEYS) {
            boolean fieldPresent = switch (key) {
                case "name" -> !isMissing(name);
                case "education" -> !isMissing(education);
                case "major" -> !isMissing(major);
                case "skills" -> !skills.isEmpty();
                case "projectNames" -> !projectNames.isEmpty();
                default -> false;
            };
            List<String> quotes = fieldPresent
                    ? validQuotes(text, source.get(key))
                    : List.of();
            evidence.put(key, quotes);
        }

        return new ResumeBasics(name, education, major, skills, projectNames, Map.copyOf(evidence));
    }

    @Override
    public List<ReviewItem> validateItems(String text, List<ReviewItem> items) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        List<ReviewItem> result = new ArrayList<>();
        for (ReviewItem item : items) {
            if (item == null) {
                continue;
            }
            String comment = item.comment() == null ? "" : item.comment().trim();
            result.add(new ReviewItem(comment, validQuotes(text, item.evidence())));
        }
        return List.copyOf(result);
    }

    private static List<String> validQuotes(String text, List<String> quotes) {
        if (quotes == null || quotes.isEmpty()) {
            return List.of();
        }
        Set<String> valid = new LinkedHashSet<>();
        for (String quote : quotes) {
            if (containsQuote(text, quote)) {
                valid.add(quote.trim());
            }
        }
        return List.copyOf(valid);
    }

    private static boolean containsQuote(String text, String quote) {
        if (text == null || quote == null) {
            return false;
        }
        String normalizedQuote = normalizeForMatch(quote);
        if (normalizedQuote.isEmpty()) {
            return false;
        }
        return normalizeForMatch(text).contains(normalizedQuote);
    }

    /**
     * 去掉空白和常见 Markdown 标记，统一全半角标点并忽略英文大小写。
     * 不做语义改写，避免把模型改写过的引文误判成原文。
     */
    private static String normalizeForMatch(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value.replace('\u3000', ' ').replace('\u00A0', ' ');
        normalized = normalized.replaceAll("^[\\s#>*\\-•·]+", "");
        normalized = normalized.replaceAll("\\s+", "");
        normalized = normalized
                .replace('：', ':')
                .replace('，', ',')
                .replace('。', '.')
                .replace('；', ';')
                .replace('（', '(')
                .replace('）', ')')
                .replace('、', ',');
        normalized = normalized.replaceAll("[\"'“”‘’「」『』]", "");
        return normalized.toLowerCase(Locale.ROOT);
    }

    private static String scalar(String value) {
        if (value == null) {
            return MISSING;
        }
        String trimmed = value.trim();
        return isMissing(trimmed) ? MISSING : trimmed;
    }

    private static List<String> list(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        Set<String> result = new LinkedHashSet<>();
        for (String value : values) {
            if (value == null) {
                continue;
            }
            String trimmed = value.trim();
            if (!trimmed.isEmpty() && !isMissing(trimmed)) {
                result.add(trimmed);
            }
        }
        return List.copyOf(result);
    }

    private static boolean isMissing(String value) {
        String compact = value.replace(" ", "").replace("\u3000", "").trim();
        return compact.isEmpty()
                || compact.equals("未提及")
                || compact.equals("【未提及】")
                || compact.equalsIgnoreCase("N/A")
                || compact.equalsIgnoreCase("NA")
                || compact.equals("未知")
                || compact.equals("暂无");
    }
}
