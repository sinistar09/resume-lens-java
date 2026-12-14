# 联调基线（v1.0-rc1，待三人评审）

JDK 21，执行 `./gradlew clean build`。Windows 使用 `gradlew.bat`。Web 和 API 同源：`http://localhost:8080/`。

- `./gradlew bootRun --args='--spring.profiles.active=demo'`：仅返回虚构固定样例，不调用模型。
- `./gradlew bootRun`：自动注入 A、B 提供的 Spring Bean。未接入时按 MODEL_CALL_FAILED 处理，不回退到样例。
- `java -jar build/libs/resume-lens-java.jar --spring.profiles.active=console,demo`：控制台联调；真实联调去掉 `,demo`。选 4 后选 5 导出，进程退出后内存记录清空。

## Java

包根 `com.team.resume`。共享字段及错误码以 `model`、`common` 为准；共享 JSON 在 `src/test/resources/contract`。改动须先三人确认并更新版本。

- A：`extraction.ResumeExtractionService.extract(text)` 返回 ResumeBasics；`llm.StructuredOutputInvoker.invoke(systemPrompt,userPrompt,type)` 与 `llm.EvidenceValidator` 负责结构化输出和依据校验。
- B：`review.HrReviewService.review(text,basics,jobDescription)` 返回 HrReview。空岗位描述为 null。
- C：BASIC 仅调用 A，HR 依次调用 A、B。A/B 失败抛 AnalysisException，消息不可包含密钥或简历原文。

## HTTP

1. `POST /api/resume-analyses`，JSON 示例：`{"mode":"BASIC","text":"姓名：林晓 专业：软件工程"}`。HR 可选字符串 jobDescription。
2. `POST /api/resume-analyses/batch`，multipart 字段 mode、一个或多个同名 files、可选 jobDescription。单文件也走此路由。UTF-8 TXT，允许 BOM。按输入顺序返回，单条出错仍返回 200。
3. `GET /api/resume-analyses/{analysisId}/export`，返回带 BOM 的 UTF-8 CSV，16 列，全字段双引号、CRLF、数组和依据用 JSON。结果只在当前进程内暂存。

前两项成功返回 AnalysisResponse；失败条目保留 source，basics/hrReview 为 null。请求错误返回 `{code,message}`：400 参数或文本、413 总体超限、404 结果不存在、502 模型输出错误、503 模型调用失败、500 内部错误。
