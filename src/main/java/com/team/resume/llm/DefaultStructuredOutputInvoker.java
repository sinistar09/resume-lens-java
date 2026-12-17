package com.team.resume.llm;

import com.team.resume.common.AnalysisException;
import com.team.resume.common.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.stereotype.Component;

/**
 * 结构化输出调用器：ChatClient → 原始 JSON 文本 → BeanOutputConverter 映射为 record。
 * 首次解析失败时带错误信息重试一次；模型调用本身失败则直接抛 MODEL_CALL_FAILED。
 */
@Component
public class DefaultStructuredOutputInvoker implements StructuredOutputInvoker {

    private static final Logger log = LoggerFactory.getLogger(DefaultStructuredOutputInvoker.class);

    private final ChatClient chatClient;
    private final LlmProperties properties;

    public DefaultStructuredOutputInvoker(ChatClient chatClient, LlmProperties properties) {
        this.chatClient = chatClient;
        this.properties = properties;
    }

    @Override
    public <T> T invoke(String systemPrompt, String userPrompt, Class<T> type) {
        if (type == null) {
            throw new AnalysisException(ErrorCode.MODEL_OUTPUT_INVALID, "输出类型为空");
        }
        if (isBlank(systemPrompt) || isBlank(userPrompt)) {
            throw new AnalysisException(ErrorCode.INTERNAL_ERROR, "模型提示词不能为空");
        }
        if (properties.resolvedApiKey().isEmpty()) {
            throw new AnalysisException(ErrorCode.MODEL_CALL_FAILED, "未配置 LLM_API_KEY");
        }

        BeanOutputConverter<T> converter = new BeanOutputConverter<>(type);
        String prompt = userPrompt + "\n\n" + converter.getFormat();

        String raw = callModel(systemPrompt, prompt);
        try {
            return convert(converter, raw);
        } catch (RuntimeException firstFailure) {
            log.warn("模型输出解析失败，尝试修复一次：{}", firstFailure.getClass().getSimpleName());
            String repairPrompt = repairPrompt(userPrompt, raw, firstFailure, converter.getFormat());
            String repaired = callModel(systemPrompt, repairPrompt);
            try {
                return convert(converter, repaired);
            } catch (RuntimeException secondFailure) {
                throw new AnalysisException(ErrorCode.MODEL_OUTPUT_INVALID,
                        "模型输出无法解析（已重试）", firstFailure);
            }
        }
    }

    private String callModel(String systemPrompt, String userPrompt) {
        try {
            String content = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .call()
                    .content();
            return content == null ? "" : content;
        } catch (AnalysisException e) {
            throw e;
        } catch (RuntimeException e) {
            log.warn("模型调用失败：{}", e.getClass().getSimpleName());
            throw new AnalysisException(ErrorCode.MODEL_CALL_FAILED, "模型调用失败", e);
        }
    }

    private <T> T convert(BeanOutputConverter<T> converter, String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("模型返回内容为空");
        }
        T value = converter.convert(raw);
        if (value == null) {
            throw new IllegalArgumentException("模型返回空对象");
        }
        return value;
    }

    private static String repairPrompt(String originalUserPrompt,
                                       String badOutput,
                                       RuntimeException failure,
                                       String format) {
        return """
                上一次输出无法被程序解析，请修正后重新输出。
                错误：%s
                要求：
                1. 只输出一个合法 JSON 对象，不要 Markdown 代码块、不要解释。
                2. 严格使用约定字段名和类型。
                3. 不要编造原文中没有的信息。

                【上一次输出】
                %s

                【原始任务】
                %s

                【格式要求】
                %s
                """.formatted(
                truncate(failure.getMessage() == null ? failure.getClass().getSimpleName() : failure.getMessage(), 300),
                truncate(badOutput, 1200),
                originalUserPrompt,
                format);
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max) + "…";
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
