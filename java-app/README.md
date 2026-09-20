# 校园消费生态智能访谈系统（Java 重构版）

这是上级目录 Python（Streamlit）版本核心流程的 Java 重构：**学生端访谈 + 报告生成 + 最小商家后台**。

## 技术栈

- Java 21 + Spring Boot 3.5（Web / Thymeleaf / 调度）
- Jackson：与 Python 版完全兼容的 JSON 数据格式
- Spring RestClient：调用 OpenAI 兼容 Chat Completions API
- commonmark：报告 Markdown 渲染
- Maven 构建

## 功能范围（核心版）

| 功能 | Python 版 | Java 版 |
|------|-----------|---------|
| 学生端聊天访谈（开场白→槽位提问→追问→观点确认→告别） | ✅ | ✅ |
| 无效输入过滤（辱骂/刷屏/空洞），过滤计数入报告 | ✅ | ✅ |
| LLM 回答评估 + 规则兜底（LLM 不可用时降级） | ✅ | ✅ |
| 观点确认摘要 + “需要修改”补充更新 | ✅ | ✅ |
| 访谈完成自动生成 Markdown 报告（含 AI 分析建议） | ✅ | ✅ |
| 会话/报告 JSON 文件存储（data/sessions、data/reports） | ✅ | ✅（同一目录，数据互通） |
| 超时未完成会话周期清理（默认 24h） | ✅ | ✅ |
| 商家后台：报告列表 / 预览 / 删除 / 改名 | ✅ | ✅（精简版） |
| 链接/二维码生成、MD/PDF/Word/ZIP 导出、批量操作 | ✅ | ⏳ 后续迭代 |

## 环境要求

- JDK 21+
- Maven 3.9+
- 可选：`LLM_API_KEY` 等（未配置时访谈走本地规则，流程可完整跑通）

## 运行

```bash
cd java-app
mvn spring-boot:run
```

或打包运行：

```bash
mvn package -DskipTests
java -jar target/campus-interview-1.0.0.jar
```

默认端口 `8501`（与 Python 版一致）。

- 商家后台：http://localhost:8501/owner
- 学生端访谈（示例）：http://localhost:8501/interview?scenario=canteen&shop=一食堂

环境变量（与 Python 版同名）：`LLM_API_KEY`、`LLM_BASE_URL`、`LLM_MODEL`、`LLM_TIMEOUT_SECONDS`、`APP_BASE_URL`。

## 数据兼容

Java 版直接读写上级项目的 `config/scenarios/*.json`、`data/sessions/*.json`、`data/reports/*.json`
（从 `java-app/` 目录启动时自动回退到上级目录；从 ics 根目录启动则与 Python 版完全同路径）。
会话与报告字段名与 Python 版一一对应，两种实现产生的数据可互相读取。

## 与 Python 版的结构对应

| Python | Java |
|--------|------|
| `app.py`（访谈页面） | `web/InterviewController` + `templates/interview.html` |
| `app.py`（商家后台） | `web/OwnerController` + `templates/owner.html`、`preview.html` |
| `src/controller.py` | `service/InterviewEngine` |
| `src/analyzer.py` | `service/Analyzer` |
| `src/llm_client.py` | `service/LlmClient` |
| `src/config_loader.py` | `service/ConfigLoader` |
| `src/session_persistence.py` | `service/SessionPersistence` |
| `src/report_repository.py` | `service/ReportRepository` |
| `src/report.py` | `service/ReportGenerator` |
| `src/models.py` | `model/`（InterviewSession、SlotValue、ReportRecord、ScenarioConfig、InterviewState） |

## 后续迭代（未包含在本核心版）

- 商家端：访谈链接与二维码生成（ZXing）、按名称/类型/场景/店铺筛选、分页
- 导出：Markdown / PDF（OpenPDF）/ Word（POI）/ 批量 ZIP
- AI 生成总结报告（LlmClient 已具备能力，缺后台入口）
- 报告批量选择、单选改名 UI
