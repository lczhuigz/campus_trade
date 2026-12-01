# agent.md · 项目速查（AI 代理）

> 完整开发约定、常见坑与变更流程见 [`AGENTS.md`](AGENTS.md)。本文件保留最常用的上下文，方便快速进入工作状态。

## 项目是什么

校园二手物品交易平台：**Tomcat 10.1+/11 + Jakarta Servlet 6 + 原生 JDBC + MySQL 8 + Druid + Jackson + JWT**，Maven 打 WAR；前端是原生 HTML/CSS/JS（fetch Ajax），前后端通过 JSON API 分离，后端按 `web → service → dao → config` 分层。

## 三条命令

```bash
mvn -o test                 # H2 内存库跑 JUnit，不依赖 MySQL
mvn -DskipTests package     # 生产 WAR：target/campus-trade.war（不含 H2）
mvn -Pdemo -DskipTests package  # 演示 WAR：target/campus-trade-demo.war（内置 H2）
```

本地无 MySQL 时用 H2 演示模式，启动参数见 [`docs/04-部署与测试.md`](docs/04-部署与测试.md#5-h2-演示模式本机没有-mysql)。

## 关键路径

| 路径 | 作用 |
|---|---|
| `src/main/java/com/campus/trade/web` | Servlet 控制器、过滤器、`BaseServlet` |
| `.../service` | 业务规则、权限、事务（`Db.inTransaction`） |
| `.../dao` | 原生 JDBC，方法显式接收 `Connection` |
| `.../model` / `.../dto` | 实体 POJO / 请求响应 record |
| `src/main/resources/application.properties` | 全部配置 |
| `src/main/webapp` | 前端页面（用户端 + `admin/`） |
| `sql/01_schema.sql` | MySQL 结构 |
| `src/test/resources/schema-h2.sql` | H2 测试结构（必须与 MySQL 同步） |
| `docs/03-API.md` | 前后端唯一接口契约 |

## 不要破坏

1. 时间格式固定 `yyyy-MM-dd HH:mm:ss`（`JsonUtil`）。
2. 金额用 `BigDecimal` / `DECIMAL(10,2)`。
3. 密码用 `PasswordUtil` 的 PBKDF2 格式；`passwordHash` 不得出现在 JSON。
4. 认证用 `Authorization: Bearer <JWT>`，不要改回 Session/Cookie。
5. Controller 不写 SQL，DAO 不写业务；多表写用 `Db.inTransaction`。
6. 改接口必须同步 `docs/03-API.md` 与前端。
7. 改表必须同步 MySQL 脚本、H2 脚本、数据库设计文档、DAO、测试。
8. 上传文件放 `app.upload.dir`（Web 应用之外），不要写进 `webapp`。

## 新增接口流程

`docs/03-API.md` 定契约 → 更新两套 SQL/文档 → Model/DTO → DAO → Service（校验/权限/事务）→ Servlet 路由 → JUnit（成功/参数/越权/404/409）→ 前端调用 → `mvn test` + `mvn package`。

## 提交前

```bash
mvn -o test
mvn -DskipTests package
```

确认没有明文密钥、没有调试日志、关键页面在桌面与手机宽度下可用。

## 文档

- 架构：[`docs/01-项目架构.md`](docs/01-项目架构.md)
- 数据库：[`docs/02-数据库设计.md`](docs/02-数据库设计.md)
- 接口：[`docs/03-API.md`](docs/03-API.md)
- 部署：[`docs/04-部署与测试.md`](docs/04-部署与测试.md)
