package com.team.resume;

import com.team.resume.llm.LlmConfig;
import com.team.resume.llm.LlmProperties;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import com.team.resume.web.DeviceKeyStore;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"resume.llm.api-key=", "resume.llm.base-url=http://127.0.0.1:1"})
@AutoConfigureMockMvc
class WebModelConfigTest {
    private static final String API = "/api/resume-analyses";
    private static final String TEXT = "姓名：林晓 专业：软件工程 技能：Java";
    private static final String BODY = "{\"mode\":\"BASIC\",\"text\":\"" + TEXT + "\"}";
    @Autowired MockMvc mvc;
    @Autowired LlmProperties settings;
    @MockitoSpyBean LlmConfig config;
    @MockitoBean DeviceKeyStore store;

    @Test void savedKeyStaysOnServerAndCanBeDeleted() throws Exception {
        var saved = mvc.perform(put("/api/device-key").header("X-Resume-Device", "true")
                        .header("Sec-Fetch-Site", "same-origin").header("Authorization", "Bearer device-test"))
                .andExpect(status().isNoContent()).andReturn().getResponse();
        var cookie = saved.getCookie("resume_device");
        assertThat(cookie).isNotNull();
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getValue()).doesNotContain("device-test");
        verify(store).save(cookie.getValue(), "device-test");
        when(store.read(cookie.getValue())).thenReturn("device-test");
        String json = new ClassPathResource("contract/basics-missing.json").getContentAsString(UTF_8);
        ChatModel model = prompt -> new ChatResponse(List.of(new Generation(new AssistantMessage(json))));
        doReturn(ChatClient.builder(model).build()).when(config).chatClient(any());
        mvc.perform(post(API).cookie(cookie).header("X-Resume-Device", "true")
                        .header("Sec-Fetch-Site", "same-origin").contentType("application/json").content(BODY))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].status").value("SUCCESS"));
        verify(config).openAiApi(argThat(properties -> properties.resolvedApiKey().equals("device-test")));
        mvc.perform(delete("/api/device-key").cookie(cookie).header("X-Resume-Device", "true")
                        .header("Sec-Fetch-Site", "same-origin"))
                .andExpect(status().isNoContent()).andExpect(cookie().maxAge("resume_device", 0));
        verify(store).delete(cookie.getValue());
        mvc.perform(get("/api/device-key").header("X-Resume-Device", "true").header("Sec-Fetch-Site", "same-origin"))
                .andExpect(status().isOk()).andExpect(content().string("false"));
    }

    @Test void crossSiteOrRemoteRequestsCannotManageStoredKeys() throws Exception {
        mvc.perform(put("/api/device-key").header("X-Resume-Device", "true").header("Sec-Fetch-Site", "cross-site")
                        .header("Authorization", "Bearer device-test"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/device-key").header("X-Resume-Device", "true").header("Sec-Fetch-Site", "same-origin")
                        .with(request -> { request.setRemoteAddr("192.0.2.1"); return request; }))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(store);
    }

    @Test void webCredentialsAreRequestScoped() throws Exception {
        String json = new ClassPathResource("contract/basics-missing.json").getContentAsString(UTF_8);
        ChatModel model = prompt -> new ChatResponse(List.of(new Generation(new AssistantMessage(json))));
        doReturn(ChatClient.builder(model).build()).when(config).chatClient(any());
        var response = mvc.perform(post(API).contentType("application/json").content(BODY)
                        .header("Authorization", "Bearer first-test-key").header("X-Resume-Model", "test-model"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].basics.name").value("林晓"))
                .andReturn().getResponse();
        assertThat(response.getContentAsString(UTF_8)).doesNotContain("first-test-key");
        verify(config).openAiApi(argThat(properties -> properties.resolvedApiKey().equals("first-test-key")
                && properties.resolvedModel().equals("test-model")
                && properties.resolvedBaseUrl().equals("https://api.deepseek.com")));
        mvc.perform(multipart(API + "/batch").file(new MockMultipartFile("files", "test.txt", null, TEXT.getBytes(UTF_8)))
                        .param("mode", "BASIC").header("Authorization", "Bearer second-test-key"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].status").value("SUCCESS"));
        verify(config).openAiApi(argThat(properties -> properties.resolvedApiKey().equals("second-test-key")
                && properties.resolvedModel().equals(new LlmProperties().resolvedModel())));
        assertThat(settings.resolvedApiKey()).isEmpty();
        mvc.perform(post(API).contentType("application/json").content(BODY))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value("MODEL_CALL_FAILED"));
    }
}
