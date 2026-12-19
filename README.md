# 简历文本信息抽取工具

**Resume Lens** 是一个 Java 课程项目。你可以粘贴简历，或一次上传多份 UTF-8 TXT 文件，查看逐份分析结果并导出 CSV。网页和控制台(cli)共用同一套分析与导出逻辑。

| 模式 | 输出内容 |
| --- | --- |
| 简洁提取（`BASIC`） | 姓名、学历、专业、技能、项目名称及对应的原文依据 |
| HR 深度点评（`HR`） | 在基础信息上增加优势、短板和岗位适配建议，可选填岗位描述 |

## 页面展示
https://github.com/user-attachments/assets/1456c040-18ff-48e7-ba5c-d0ac42756b0f

## 快速体验

准备 **JDK 21** 和 Git。仓库自带 Gradle Wrapper，首次运行需要联网下载 Gradle 和依赖。网页由 Spring Boot 直接提供，不需要安装 Node.js。

```sh
git clone https://github.com/star09x/resume-lens-java.git
cd resume-lens-java
```

在仓库根目录启动演示服务：

```bash
# Linux / macOS
./gradlew bootRun --args="--spring.profiles.active=demo"
```

```powershell
# Windows PowerShell
.\gradlew.bat bootRun --args="--spring.profiles.active=demo"
```

Web 服务启动成功后会自动打开默认浏览器，演示和正式模式均适用。若未弹出，请手动访问 [http://localhost:8080/](http://localhost:8080/)。保持终端运行，按 `Ctrl+C` 停止服务。

如需关闭自动打开，可在启动参数中加入 `--resume.open-browser=false`，例如 `./gradlew bootRun --args="--resume.open-browser=false"`。控制台模式不会打开浏览器。


### 在网页中配置 DeepSeek

演示模式只返回固定样例，不需要密钥。要分析实际输入，先停止演示服务，再运行 `./gradlew bootRun`（Windows PowerShell：`.\gradlew.bat bootRun`），不要加 `demo` 参数。

1. 访问 `http://localhost:8080/`，点击右上角「API 设置」。
2. 粘贴 DeepSeek API Key，模型名称可留空。需要下次自动使用时勾选「记住 API Key」，再点击「应用设置」。这一步不调用模型，也不验证余额。
3. 输入虚构简历，点击「开始分析」。真实调用会将正文发送至 DeepSeek 并可能产生费用。批量和 HR 分析会发起多次请求。

默认不勾选，临时密钥刷新即清除。记忆功能仅供本机使用：密钥存入系统密钥库，浏览器通过有效期一年的 HttpOnly Cookie 保存随机标识，不保存密钥原文。请使用同一浏览器和地址，不要在共享设备上勾选。系统密钥库不可用时可取消勾选，临时使用。

随时打开「API 设置」→「清除密钥」即可删除本机记录。取消勾选并应用也会删除已保存的密钥；如需继续临时使用，请重新填写。清除浏览器数据前请先在网页清除密钥，否则需在系统密钥管理器中删除 `Resume Lens - DeepSeek` 条目。此操作不撤销 DeepSeek 平台上的密钥，也不修改服务端环境变量。网页填写的密钥仅发往 DeepSeek 官方服务，控制台仍使用服务端配置。

### 试一遍完整流程

1. 点击「填入示例」，选择「简洁提取」并开始分析。展开「查看原文依据」，了解各字段的展示方式。
2. 切换到「HR 深度点评」，填写可选的岗位描述，再次分析并查看点评。
3. 选择「上传 TXT」，同时上传一份有内容的 TXT 和一份空文件。结果按上传顺序排列，空文件会标为失败，不影响其他文件。
4. 点击「下载 CSV」。每份输入对应一行，失败行也会保留错误码和原因。请及时下载，服务重启后旧链接会失效。

## 输入与导出

以下为[默认配置](src/main/resources/application.properties)，正式联调前可能调整。

| 项目 | 限制或格式 |
| --- | --- |
| 粘贴简历 | 至少 10 个非空白字符，正文最长 20,000 字符 |
| 文件 | `.txt`，扩展名不区分大小写；UTF-8，可带 BOM；每份不超过 1 MiB，正文同样受长度上限约束 |
| 批量上传 | 每次 1–20 份，整个请求不超过 50 MiB |
| 岗位描述 | 仅 HR 模式使用，最多 5,000 字符，空白视为未填写 |
| CSV | UTF-8 带 BOM；技能、项目、依据和点评以 JSON 保存 |
| 结果缓存 | 仅在进程内保留最近 20 次分析，过期后需重新分析 |

## 测试、打包与控制台

```sh
./gradlew test
./gradlew clean build
java -jar build/libs/resume-lens-java.jar --spring.profiles.active=console,demo
```

控制台不会启动网页服务。选择 `1` 粘贴简历，单独输入一行 `.` 结束；选择 `2` 读取单份文件，`3` 切换模式。选择 `4` 批量抽取时，每行输入一个文件路径，空行结束。随后选择 `5` 将最近一次批量结果导出到当前目录，输入 `0` 退出。

## HTTP 接口

| 方法与路径 | 参数 | 返回 |
| --- | --- | --- |
| `POST /api/resume-analyses` | JSON：`mode`、`text`，可选 `jobDescription` | 单条分析结果 |
| `POST /api/resume-analyses/batch` | 表单 `multipart/form-data`：`mode`、可重复的 `files`，可选 `jobDescription` | 按输入顺序返回结果 |
| `GET /api/resume-analyses/{analysisId}/export` | 前两项响应中的 `analysisId` | CSV 附件 |

演示服务启动后，可在 Bash 中直接试用：

```bash
curl -sS http://localhost:8080/api/resume-analyses \
  -H 'Content-Type: application/json' \
  -d '{"mode":"BASIC","text":"姓名：林晓，专业：软件工程，技能：Java"}'
```

## 许可证

[MIT](LICENSE)
