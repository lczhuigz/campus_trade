# AGENTS.md · 给 AI 协作代理的项目说明

> 本文件面向在此仓库工作的 AI 编码代理（以及第一次接手的人类开发者）。开始修改前请先读完本文与 `docs/01-项目架构.md`、`docs/03-API.md`。

---

## 1. 项目一句话

校园二手物品交易平台：**Tomcat 10.1+/11 + Jakarta Servlet 6 + 原生 JDBC + MySQL 8 + Druid + Jackson + JWT**，Maven 打 WAR，前端为原生 HTML/CSS/JS（fetch Ajax），前后端通过 JSON API 分离，MVC 分层。

当前状态：后端接口、数据库脚本、JUnit 测试、用户端与后台前端页面均已实现；`mvn test` 与 `mvn package` 应保持通过。

---

## 2. 不可破坏的约定

1. **API 契约**：`docs/03-API.md` 是前后端唯一契约。改接口必须同步改文档与前端，不允许只改后端。
2. **分层依赖**：`web → service → dao → config`。Servlet 不写 SQL，DAO 不写业务规则，Service 不碰 `HttpServletRequest`。
3. **时间格式**：JSON 一律 `yyyy-MM-dd HH:mm:ss`（`JsonUtil` 全局配置），不要改回 ISO。
4. **金额**：`BigDecimal` / `DECIMAL(10,2)`，禁止 `double`。
5. **密码**：`PasswordUtil` 的 PBKDF2 格式不能变；`passwordHash` 永远不能出现在 JSON 中（`@JsonIgnore`）。
6. **认证**：JWT 放在 `Authorization: Bearer`；不要改成 Cookie/Session，否则前端与 CORS 都要重做。
7. **数据库改动**：必须同时更新 `sql/01_schema.sql`、`src/test/resources/schema-h2.sql`、`docs/02-数据库设计.md`，以及相关 DAO/测试。
8. **H2 兼容**：测试与本地演示使用 H2 的 MySQL 模式，SQL 不要用 MySQL 专有函数（如 `DATE_SUB`、`IFNULL`）除非 H2 也支持；日期补全放在 Java 层。
9. **上传目录**：在 Web 应用之外（默认 `${user.home}/campus-trade-uploads`，可用 `APP_UPLOAD_DIR` 覆盖），不要把用户上传文件写进 `src/main/webapp`。**不要**改回 `${catalina.base}`：IDEA 运行与独立 Tomcat 的 `catalina.base` 不同，会让已上传图片 404。
10. **Tomcat 版本**：本项目是 `jakarta.servlet`（Tomcat 10.1+/11），**不能**部署到 Tomcat 9（`javax.servlet`）。

---

## 3. 常用命令

> Windows PowerShell / Linux Bash 均适用（路径自行调整）。

```bash
# 编译
mvn -q -DskipTests compile

# 跑测试（使用 H2，不依赖本机 MySQL）
mvn test

# 打包（MySQL 生产包）→ target/campus-trade.war
mvn clean package

# 打包 H2 演示包（WAR 内置 H2 驱动）→ target/campus-trade-demo.war
mvn -Pdemo clean package

# 生成密码摘要（用于 SQL 演示数据）
javac -cp target/classes -d tools/classes tools/PasswordHashGenerator.java
java -cp "target/classes;tools/classes" PasswordHashGenerator "NewPass123"
```

部署：

```bash
# 复制到 Tomcat
cp target/campus-trade.war $CATALINA_HOME/webapps/

# 启动（前台）
$CATALINA_HOME/bin/catalina.sh run
# Windows
%CATALINA_HOME%\bin\catalina.bat run
```

访问：`http://localhost:8080/campus-trade/`

---

## 4. 环境与初始化

### 4.1 MySQL 模式（正式）

1. 安装 JDK 21、Maven 3.8+、MySQL 8、Tomcat 10.1+。
2. 建库建表：
   ```bash
   mysql -u root -p < sql/01_schema.sql
   mysql -u root -p < sql/02_seed.sql   # 可选演示数据
   ```
3. 修改 `src/main/resources/application.properties` 的 `db.username` / `db.password`，或用环境变量覆盖：
   ```bash
   DB_URL="jdbc:mysql://localhost:3306/campus_trade?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"
   DB_USERNAME=root
   DB_PASSWORD=your-password
   APP_JWT_SECRET=please-change-me-to-a-long-random-string
   ```
4. `mvn clean package`，把 WAR 放进 Tomcat。

### 4.2 H2 演示模式（本机没有 MySQL 时）

```bash
# 构建内置 H2 的 WAR
mvn -Pdemo clean package

# 部署为 campus-trade.war，启动 Tomcat 前设置：
DB_DRIVER=org.h2.Driver
DB_URL="jdbc:h2:mem:campus_trade;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;INIT=RUNSCRIPT FROM 'file:/绝对路径/src/test/resources/schema-h2.sql'"
DB_USERNAME=sa
DB_PASSWORD=
APP_BOOTSTRAP_DEMO_DATA=true
APP_UPLOAD_DIR=$HOME/campus-trade-uploads
DB_POOL_INITIAL_SIZE=1
DB_POOL_MIN_IDLE=1

$CATALINA_HOME/bin/catalina.sh run
```

- 建表脚本通过 H2 `INIT` 在每个新连接上执行，全部为 `IF NOT EXISTS`，可重复执行。
- 演示数据由 `BootstrapService → DemoDataService` 启动时幂等生成（`items` 为空才执行）。
- 内存库重启即重置；数据需持久化时使用文件库 + `sql/h2-seed.sql`，但同一时间只允许一个进程写入，且在受限沙箱中可能被以只读方式打开。
- Windows 下使用绝对路径，路径分隔符用 `/`。

> 演示包只是本地便利，交付生产时使用默认的 `mvn package`（不含 H2）。

---

## 5. 目录速查

| 路径 | 内容 |
|---|---|
| `src/main/java/com/campus/trade/common` | `ApiResponse`、`PageResult`、`BusinessException` |
| `.../config` | `AppConfig`、`DataSourceFactory`、`Db`（连接与事务）、`AppContextListener` |
| `.../model` | 数据库实体 POJO |
| `.../dto` | 请求/响应 `record` |
| `.../dao` | `BaseDao` + 各表 DAO，方法显式接收 `Connection` |
| `.../service` | 业务、校验、权限、事务 |
| `.../util` | JSON / JWT / 密码 / 校验 / 请求 / 上传 |
| `.../web` | `BaseServlet`、`WebUtil`、过滤器、Servlet |
| `src/main/resources/application.properties` | 所有配置项 |
| `src/main/webapp` | 前端静态页面（不要在这里写 Java） |
| `sql/` | MySQL 结构、种子、H2 种子 |
| `src/test/java` | JUnit 测试；`TestDatabase` 负责 H2 初始化 |
| `docs/` | 架构、数据库设计、API、部署 |
| `tools/PasswordHashGenerator.java` | 生成 PBKDF2 摘要 |

---

## 6. 新增一个接口的标准流程

以“物品留言”为例：

1. **定契约**：在 `docs/03-API.md` 增加方法、路径、请求/响应、错误码。
2. **建表**：更新 `sql/01_schema.sql`、`src/test/resources/schema-h2.sql`、`docs/02-数据库设计.md`。
3. **Model/DTO**：`model/ItemMessage.java`（POJO，含 getter/setter）、`dto/CreateMessageRequest.java`（record）。
4. **DAO**：`dao/ItemMessageDao.java`，继承 `BaseDao`，方法签名 `xxx(Connection conn, ...)`，SQL 全部用 `?`。
5. **Service**：`service/ItemMessageService.java`，做参数校验、权限判断；多表写用 `Db.inTransaction`。
6. **Servlet**：在合适的 `@WebServlet("/api/items/*")` 中加路由，或在 `web/servlet` 新建；调用 `requireUser` / `currentUser`。
7. **测试**：在 `src/test/java` 增加服务级测试（H2），覆盖正常、参数错误、越权、404/409。
8. **前端**：按契约调用，错误走统一 toast；新增字段注意 XSS 转义。
9. **回归**：`mvn test` + `mvn package`，部署后手工点一遍相关页面。

---

## 7. 编码约定

### 7.1 Java

- Java 21（LTS）；DTO 用 `record`，实体用普通 POJO（DAO 需要 setter）。
- 不用 Lombok（避免注解处理器与 IDE 配置问题）。
- 类名大驼峰，方法/变量小驼峰，常量全大写；包名全小写。
- 所有 public 方法尽量有 JavaDoc；业务错误用中文提示。
- 捕获异常时不要吞掉；DAO 层统一抛 `DataAccessException`。
- 日志使用 `java.util.logging.Logger`，不要引入 Log4j/SLF4J。

### 7.2 控制器

```java
@WebServlet("/api/xxx/*")
public class XxxServlet extends BaseServlet {
    private final XxxService service = new XxxService();

    @Override
    protected Object handleGet(HttpServletRequest req, HttpServletResponse resp) {
        List<String> segments = segments(req);
        User user = requireUser(req);        // 需要登录
        return service.query(...);           // 返回对象，由 BaseServlet 包 ApiResponse
    }
}
```

- 返回值即 `data`，不要手动 `writeJson`（除非返回 HTML/文件）。
- 抛 `BusinessException` 表达业务错误，不要 `resp.setStatus` + 手写 JSON。
- 路径参数用 `segments(req)` / `pathId(req, index)`，查询参数用 `RequestUtil`。

### 7.3 事务

```java
Db.inTransaction(conn -> {
    // 多次 DAO 调用
    return result;
});
```

- 不要在事务里做 HTTP 调用、发邮件、读大文件。
- 只读查询用 `Db.withConnection`。
- DAO 方法禁止自己 `commit` / `close` 传入的连接。

### 7.4 SQL

- 表名/字段名用反引号包裹（`` `status` ``），避免关键字冲突。
- 分页统一 `LIMIT ? OFFSET ?`。
- 排序字段必须来自白名单，不能拼接用户输入。
- 模糊搜索用 `LIKE ?`，参数为 `%kw%`；注意数据量大时的性能。
- 新增索引要说明用途，并同步数据库设计文档。

### 7.5 前端

- 所有请求走 `js/api.js`，不要页面里裸写 `fetch`。
- 所有动态文本走 `App.escapeHtml`（或 `textContent`），禁止直接拼 `innerHTML`。
- 图片地址用 `App.assetUrl(path)` 拼接上下文。
- 登录态以 `ct_token` + `/auth/me` 为准；401 统一跳登录并带 `redirect`。
- 管理后台接口失败要展示后端 `message`，不要静默。

---

## 8. 测试要求

- 新业务至少覆盖：成功路径、参数校验失败、未登录/越权、资源不存在、状态冲突。
- 使用 `TestDatabase.reset()` 重置 H2，`TestFixtures` 造用户/分类。
- 测试方法名用英文，断言消息可中文。
- 不要写依赖执行顺序的测试；不要依赖真实时间（需要时用固定时间或容差）。
- 提交前必须：

```bash
mvn -o test          # 离线也应通过（依赖已缓存）
mvn -DskipTests package
```

---

## 9. 常见坑

| 现象 | 原因 / 解决 |
|---|---|
| 启动报 `ClassNotFoundException: jakarta.servlet...` | 用了 Tomcat 9；换 Tomcat 10.1+/11 |
| 启动报数据库连接失败 | MySQL 未启动、库未建、账号密码错；看 Tomcat 日志 |
| 页面 404 / 接口路径多一层 | WAR 上下文是 `/campus-trade`；前端用 `APP_CTX` 自动拼接，不要写死 `/api` |
| 上传成功但图片 404 | 先看启动日志 `上传目录:` 打印的路径，确认 `app.upload.dir` 指向的目录存在、可写且与上传时一致；`FileServlet` 只服务该目录。换启动方式（IDEA ↔ 独立 Tomcat）、换电脑或清理 Tomcat 基目录都会换掉目录，历史图片会变成 404，迁移步骤见 `docs/04-部署与测试.md` §10 |
| 中文乱码 | 确认 `EncodingFilter` 生效、数据库/表 `utf8mb4`、响应 `charset=UTF-8` |
| H2 测试报表不存在 | `schema-h2.sql` 未同步新增表/字段 |
| `mvn` 下载依赖失败 | 网络/镜像问题；本项目依赖已缓存在本机 `.m2` 时可加 `-o` 离线构建 |
| 前端改了没生效 | 浏览器缓存；硬刷新，或确认改的是 `src/main/webapp` 而不是 `target` |
| 演示账号登录失败 | 检查 `sql/02_seed.sql` 是否执行；密码为 `Admin@123456` / `123456` |

---

## 10. 安全红线

- 不要把真实数据库密码、JWT secret、微信/QQ app-secret 提交到仓库；用环境变量。
- 不要关闭 `PreparedStatement` 改拼接 SQL。
- 不要在日志中打印明文密码、验证码（开发模式除外）、完整 token。
- 不要为了方便把 `/api/admin/*` 的 `AdminFilter` 去掉。
- 上传文件必须校验扩展名、大小、目录穿越；不要执行用户上传的任何内容。

---

## 11. 完成定义（Definition of Done）

- [ ] `mvn test` 全绿。
- [ ] `mvn package` 成功，WAR 可部署。
- [ ] 新增/修改的接口已同步 `docs/03-API.md` 和前端。
- [ ] 数据库变更已同步 MySQL 脚本、H2 脚本、数据库设计文档。
- [ ] 关键页面在桌面与手机宽度下可用。
- [ ] 无明文密钥、无调试输出、无 `alert()` 占位交互。
- [ ] README / AGENTS 中的命令仍然可执行。
