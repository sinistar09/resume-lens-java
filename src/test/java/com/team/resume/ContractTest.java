package com.team.resume;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class ContractTest {
    static final String API = "/api/resume-analyses";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @Test void pasteAndReview() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("演示模式")));
        mvc.perform(post(API).contentType("application/json").content("""
                {"mode":"HR","text":"姓名：林晓 专业：软件工程","jobDescription":"  "}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].hrReview.fitSuggestions[0].comment").value("补充求职方向"));
    }

    @Test void batchAndExport() throws Exception {
        var result = mvc.perform(multipart(API + "/batch")
                .file(new MockMultipartFile("files", "空.txt", null, "   ".getBytes(UTF_8)))
                .file(new MockMultipartFile("files", "bad.txt", null, new byte[]{-1}))
                .file(new MockMultipartFile("files", "a,1.TXT", null, "\uFEFF姓名：林晓".getBytes(UTF_8)))
                .param("mode", "BASIC"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].error.code").value("EMPTY_TEXT"))
                .andExpect(jsonPath("$.items[1].error.code").value("INVALID_ENCODING"))
                .andExpect(jsonPath("$.items[2].status").value("SUCCESS"))
                .andExpect(jsonPath("$.items[2].hrReview").doesNotExist()).andReturn();
        String id = mapper.readTree(result.getResponse().getContentAsByteArray()).get("analysisId").asText();
        String csv = mvc.perform(get(API + "/" + id + "/export")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(UTF_8);
        assertThat(csv).startsWith("\uFEFF\"analysis_id\"").contains("\"a,1.TXT\"", "INVALID_ENCODING", "[\"\"Java\"\"]").endsWith("\r\n");
        assertThat(csv.split("\r\n")).hasSize(4);
    }

    @Test void invalidRequests() throws Exception {
        mvc.perform(post(API).contentType("application/json").content("{\"mode\":0,\"text\":\"abc\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        mvc.perform(multipart(API + "/batch").param("mode", "HR")).andExpect(status().isBadRequest());
        mvc.perform(get(API + "/missing/export")).andExpect(status().isNotFound());
    }
}
