# 简历文本信息抽取工具 · 协作指南

适用于整个仓库。开始任务前，先确认负责成员、当前分支和改动范围。阅读 `docs/interfaces.md` 了解联调基线，查看 `docs/review.md` 了解待确认事项。未达成一致的提案不作为已冻结的契约。

## 三人分工

以下 Java 包均位于 `src/main/java/com/team/resume/`。每位成员负责自己模块的实现、测试和联调样例。

### A · 基础提取与模型接入（分支 `feat-A`，从 `main` 拉出）

- 负责 `llm/`、`extraction/`，实现 `ResumeExtractionService`、`StructuredOutputInvoker` 和 `EvidenceValidator`。
- 接入模型，编写基础提取提示词；用 Spring AI 或 Jackson 将结构化输出映射为实体，校验字段、数组和原文依据，不手写字符串拆分解析器。
- 提取姓名、学历、专业、技能和项目名称。缺失的标量用 `【未提及】`，缺失的列表用 `[]`。为 B、C 提供配套的虚构简历和基础结果。
- 验收：覆盖完整、缺字段、无标题、段落重排、无效引文和模型输出异常。

### B · HR 深度点评（分支 `feat-B`，从 `main` 拉出）

- 负责 `review/`，实现 `HrReviewService` 和 HR 点评提示词。复用 A 的模型调用与证据校验接口，不重复提取基础字段。
- 根据简历原文、`ResumeBasics` 和可选岗位描述，输出优势、短板、岗位适配建议。引文来自简历原文；区分“简历未说明”和“候选人不具备”。
- 验收：同一份简历分别测试有、无岗位描述的情况，覆盖空点评列表和证据不足的情况。向 C 提供成功及失败样例。

### C · Web、批处理与集成（测试分支 `feat-C`）

- 负责 `analysis/`、`web/`、`batch/`、`validation/`、`console/`，以及页面、构建配置和项目联调。Web 与 API 同源，默认端口 `8080`。
- 维护粘贴分析、TXT 单文件及批量上传、CSV 下载。`BASIC` 只调用 A；`HR` 先调用 A，再将基础结果交给 B。空白岗位描述转为 `null`。
- 校验输入、统一 HTTP 错误响应，保证批量结果按上传顺序返回，单份失败不中断其余文件。控制台与网页复用分析和导出逻辑。
- 验收：混合上传正常、空白及非法 UTF-8 文件，核对顺序、错误码和 CSV 行数；检查两种模式、控制台菜单及导出链接失效场景。

## 共享契约与提交

- `main` 用于稳定版本和最终验收，也是 A、B 开发分支的基线。A 从 `main` 拉 `feat-A`，B 从 `main` 拉 `feat-B`；各自完成改动后向 `main` 提交 PR，说明改动、验证结果和待联调事项，由 C 评审并完成最终集成。
- `feat-C` 是 C 的测试/实验分支，接口和实现可能变化，**不作为 A、B 的分支基线或合入门禁**。C 的实验改动先在 `feat-C` 验证，确认后再以 PR 方式合入 `main`。
- 提交前检查差异，只包含本次任务的文件；不要把自己的实验分支或临时文件带进 PR。
- `model/`、`common/` 和 `src/test/resources/contract/` 为共享内容。修改字段、方法签名、错误码、HTTP 或 CSV 格式前须三人确认；同步更新版本、文档、样例和测试。
- A、B 用 `AnalysisException` 传递约定错误，C 负责映射 HTTP 状态和批量失败条目。不要把模型异常伪装成成功结果。
- 仅用虚构简历联调。通过环境变量 `LLM_API_KEY`、`LLM_BASE_URL`、`LLM_MODEL` 配置模型。禁止提交密钥、真实简历和导出数据，日志不得记录密钥或简历全文。

## 本地验证

使用 JDK 21、仓库自带的 Gradle Wrapper 和 UTF-8。Windows 将 `./gradlew` 换成 `gradlew.bat`。

- A、B 使用 Windows，C 使用 Linux。文件路径用 Path.of 或 resolve 构造，不硬编码路径分隔符；文本读写显式指定 UTF-8，文件名大小写保持一致。

- `./gradlew test`：运行测试；合并前执行 `./gradlew clean build`。
- `./gradlew bootRun --args='--spring.profiles.active=demo'`：启动固定样例。保持进程运行，浏览器访问 `http://localhost:8080/`。
- `./gradlew bootRun`：启动非演示服务。真实验收需接入 A、B 的实现并配置模型，不能用演示结果代替。
