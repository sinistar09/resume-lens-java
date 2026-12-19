package com.team.resume.web;

import com.team.resume.common.AnalysisException;
import com.team.resume.common.ErrorCode;
import com.team.resume.llm.DefaultStructuredOutputInvoker;
import com.team.resume.llm.LlmConfig;
import com.team.resume.llm.LlmProperties;
import com.team.resume.llm.StructuredOutputInvoker;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.annotation.RequestScope;

@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@Profile("!demo")
public class WebModelConfig {
    @Bean
    @Primary
    @RequestScope(proxyMode = ScopedProxyMode.INTERFACES)
    StructuredOutputInvoker requestInvoker(HttpServletRequest request, LlmConfig config,
                                          DefaultStructuredOutputInvoker fallback, DeviceKeyStore store) {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization == null && "true".equals(request.getHeader("X-Resume-Device"))) {
            String id = DeviceKeyController.account(request);
            if (id == null) throw new AnalysisException(ErrorCode.MODEL_CALL_FAILED, "已清除密钥，请重新填写");
            authorization = "Bearer " + store.read(id);
        }
        if (authorization == null) return fallback;
        String model = request.getHeader("X-Resume-Model");
        if (!authorization.matches("Bearer [!-~]{1,512}") ||
                (model != null && !model.matches("[A-Za-z0-9._-]{1,100}"))) {
            throw new AnalysisException(ErrorCode.INVALID_REQUEST, "请检查 API Key 和模型名称的格式");
        }
        LlmProperties settings = new LlmProperties();
        settings.setApiKey(authorization.substring(7));
        if (model != null) settings.setModel(model);
        var api = config.openAiApi(settings);
        var chatModel = config.openAiChatModel(api, settings);
        return new DefaultStructuredOutputInvoker(config.chatClient(chatModel), settings);
    }
}
