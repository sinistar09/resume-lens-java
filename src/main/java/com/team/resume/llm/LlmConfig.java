package com.team.resume.llm;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.openai.api.ResponseFormat;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring AI 1.1.0 手动装配。
 *
 * <p>当前依赖没有 OpenAI starter/autoconfigure，因此显式创建 OpenAiApi、OpenAiChatModel、ChatClient。
 * DeepSeek 使用 OpenAI 兼容协议；base URL 通过 LLM_BASE_URL 配置，路径显式设为 /chat/completions。</p>
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(LlmProperties.class)
public class LlmConfig {

    @Bean
    public OpenAiApi openAiApi(LlmProperties properties) {
        return OpenAiApi.builder()
                .baseUrl(properties.resolvedBaseUrl())
                .apiKey(properties.resolvedApiKey())
                .completionsPath("/chat/completions")
                .build();
    }

    @Bean
    public OpenAiChatModel openAiChatModel(OpenAiApi openAiApi, LlmProperties properties) {
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model(properties.resolvedModel())
                .temperature(0.0)
                .maxTokens(4096)
                .responseFormat(ResponseFormat.builder()
                        .type(ResponseFormat.Type.JSON_OBJECT)
                        .build())
                .reasoningEffort("none")
                .build();
        return OpenAiChatModel.builder()
                .openAiApi(openAiApi)
                .defaultOptions(options)
                .build();
    }

    @Bean
    public ChatClient chatClient(OpenAiChatModel chatModel) {
        return ChatClient.builder(chatModel).build();
    }
}
