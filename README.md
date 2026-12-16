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

看到 `Started ResumeXApplication` 后，保持终端运行，打开 [http://localhost:8080/](http://localhost:8080/)。按 `Ctrl+C` 停止服务。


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
