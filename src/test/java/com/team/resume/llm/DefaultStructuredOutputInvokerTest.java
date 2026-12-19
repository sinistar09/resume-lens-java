package com.team.resume.llm;

import com.team.resume.common.AnalysisException;
import com.team.resume.common.ErrorCode;
import com.team.resume.model.ResumeBasics;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DefaultStructuredOutputInvokerTest {

    private static final String BASICS_JSON = """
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
            """;

    @Test
    void mapsJsonToRecord() {
        FakeChatModel model = new FakeChatModel(BASICS_JSON);
        DefaultStructuredOutputInvoker invoker = invoker(model, "test-key");

        ResumeBasics result = invoker.invoke("system", "user", ResumeBasics.class);

        assertEquals("林晓", result.name());
        assertEquals(List.of("Java", "MySQL"), result.skills());
        assertEquals(1, model.calls());
    }

    @Test
    void repairsOnceWhenFirstOutputIsInvalid() {
        FakeChatModel model = new FakeChatModel("not json", BASICS_JSON);
        DefaultStructuredOutputInvoker invoker = invoker(model, "test-key");

        ResumeBasics result = invoker.invoke("system", "user", ResumeBasics.class);

        assertEquals("林晓", result.name());
        assertEquals(2, model.calls());
    }

    @Test
    void repairsOnceWhenFirstOutputIsBlank() {
        FakeChatModel model = new FakeChatModel(" ", BASICS_JSON);
        DefaultStructuredOutputInvoker invoker = invoker(model, "test-key");

        ResumeBasics result = invoker.invoke("system", "user", ResumeBasics.class);

        assertEquals("林晓", result.name());
        assertEquals(2, model.calls());
    }

    @Test
    void failsAfterSecondParseFailure() {
        FakeChatModel model = new FakeChatModel("not json", "still not json");
        DefaultStructuredOutputInvoker invoker = invoker(model, "test-key");

        AnalysisException failure = assertThrows(AnalysisException.class,
                () -> invoker.invoke("system", "user", ResumeBasics.class));

        assertEquals(ErrorCode.MODEL_OUTPUT_INVALID, failure.code());
        assertEquals(2, model.calls());
    }

    @Test
    void failsWithoutCallingModelWhenApiKeyMissing() {
        FakeChatModel model = new FakeChatModel(BASICS_JSON);
        DefaultStructuredOutputInvoker invoker = invoker(model, "");

        AnalysisException failure = assertThrows(AnalysisException.class,
                () -> invoker.invoke("system", "user", ResumeBasics.class));

        assertEquals(ErrorCode.MODEL_CALL_FAILED, failure.code());
        assertEquals(0, model.calls());
    }

    @Test
    void mapsModelExceptionToModelCallFailed() {
        ChatModel failing = prompt -> {
            throw new RuntimeException("network down");
        };
        ChatClient client = ChatClient.builder(failing).build();
        DefaultStructuredOutputInvoker invoker =
                new DefaultStructuredOutputInvoker(client, properties("test-key"));

        AnalysisException failure = assertThrows(AnalysisException.class,
                () -> invoker.invoke("system", "user", ResumeBasics.class));

        assertEquals(ErrorCode.MODEL_CALL_FAILED, failure.code());
    }

    private static DefaultStructuredOutputInvoker invoker(FakeChatModel model, String apiKey) {
        ChatClient client = ChatClient.builder(model).build();
        return new DefaultStructuredOutputInvoker(client, properties(apiKey));
    }

    private static LlmProperties properties(String apiKey) {
        LlmProperties properties = new LlmProperties();
        properties.setApiKey(apiKey);
        properties.setBaseUrl("https://api.deepseek.com");
        properties.setModel("deepseek-flash");
        return properties;
    }

    private static final class FakeChatModel implements ChatModel {

        private final Deque<String> responses;
        private int calls;

        private FakeChatModel(String... responses) {
            this.responses = new ArrayDeque<>(List.of(responses));
        }

        @Override
        public ChatResponse call(Prompt prompt) {
            calls++;
            String content = responses.isEmpty() ? "" : responses.removeFirst();
            return new ChatResponse(List.of(new Generation(new AssistantMessage(content))));
        }

        private int calls() {
            return calls;
        }
    }
}
