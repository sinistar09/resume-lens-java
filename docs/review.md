# 评审项（不代表已冻结）

- 当前按 rc1 暂定 com.team.resume、非受检 AnalysisException；字段和签名变更需三人确认。
- `application.properties`：每批 20 份（另案 100），单份 1 MiB、整体 50 MiB。容器单文件上限与总上限相同，业务层逐份检查 1 MiB，避免整批中断。粘贴至少 10 个非空白字符，正文上限 20000，岗位描述上限 5000。缓存最近 20 次。
- CSV 先按 rc1 的 16 列，不加 elapsed_ms、engine。BASIC 点评列为 []。
- A 待验证 DeepSeek base URL、模型名与 JSON Output；读取 resume.llm 下 api-key、base-url、model（对应 LLM_API_KEY、LLM_BASE_URL、LLM_MODEL）。密钥不入库。demo 不能证明真实模型可用。
- `main` 是稳定验收基线，也是 A/B 开发分支和 PR 的目标；`feat-C` 仅作为 C 的测试/实验分支，接口可能变化，不作为 A/B 的基线或合入门禁。A/B 的改动先在各自分支验证，再以 PR 方式合入 `main`。
