# 校园集市 · 校园二手物品交易平台

一个基于 **Tomcat + MySQL + JDBC + Servlet + Ajax + HTML** 的 JavaWeb 课程项目，采用 **Maven 构建、前后端分离、MVC 分层**，包含完整的用户端与管理后台。

> 前端不依赖任何框架/CDN，后端不使用 Spring，所有请求处理、JDBC 访问、事务、JWT 鉴权均以原生 JavaWeb 技术实现，适合作为课程设计、实训项目或 JavaWeb 学习参考。

## 📸 界面预览

| 首页 | 物品详情 |
|---|---|
| ![首页](screenshots/home.png) | ![物品详情](screenshots/item.png) |

| 管理后台 · 数据概览 | 个人中心 |
|---|---|
| ![管理后台](screenshots/admin-dashboard.png) | ![个人中心](screenshots/user.png) |

更多截图（登录、注册、发布、后台物品/用户/日志、移动端）见 [`screenshots/`](screenshots/)。

---

## ✨ 功能一览

### 用户端

- **邮箱注册 / 登录**：邮箱为唯一账号，PBKDF2 加盐存储密码，JWT 无状态登录
- **邮箱验证码**：注册验证（可配置是否强制）、找回密码；开发模式直接返回验证码便于演示
- **物品浏览**：关键词搜索、分类筛选、价格区间、成色筛选、四种排序、分页
- **物品详情**：图片画廊、浏览量、收藏、卖家信息、交易地点、安全提示
- **发布 / 编辑闲置**：最多 5 张图片上传、封面、成色、校区、交易地点；编辑后重新进入待审核
- **我的发布**：查看审核状态 / 驳回原因，编辑、下架、重新上架、标记已售、删除
- **我的收藏**：收藏 / 取消收藏、收藏列表
- **个人中心**：头像上传、昵称、手机号、校区、修改密码
- **第三方绑定**：微信 / QQ 绑定（未配置开放平台时优雅降级为“未配置”）

### 管理后台

- **数据概览**：用户 / 物品 / 待审核 / 收藏统计，近 7 天趋势图，分类占比，最新日志
- **物品管理**：全量查询、按审核/交易状态筛选、审核通过 / 驳回（必填原因）、强制上下架、删除
- **用户管理**：搜索、启用 / 禁用、修改角色、重置密码；不能禁用自己、不能修改自己角色、至少保留一个管理员
- **分类管理**：新增 / 编辑 / 删除，分类下有物品时禁止删除
- **操作日志**：记录管理员、动作、目标、详情、IP、时间

---

## 🧱 技术栈

| 分类 | 技术 |
|---|---|
| 语言 / 构建 | Java 21、Maven 3.8+、WAR |
| Web | Tomcat 10.1+ / 11、Jakarta Servlet 6.0、Filter、Listener |
| 数据库 | MySQL 8.0、InnoDB、utf8mb4 |
| 数据访问 | 原生 JDBC、PreparedStatement、Druid 连接池、手写事务模板 |
| JSON | Jackson 2.17（含 JavaTime） |
| 认证 | JWT（java-jwt 4.4，HS256）、PBKDF2-HMAC-SHA256 |
| 前端 | HTML5、CSS3、原生 JavaScript（fetch Ajax） |
| 测试 | JUnit 5、H2（MySQL 兼容模式）、内嵌 Tomcat 依赖 |

---

## 🚀 快速开始

### 1. 初始化数据库

```bash
mysql -u root -p < sql/01_schema.sql
mysql -u root -p < sql/02_seed.sql
```

### 2. 修改数据库配置

编辑 `src/main/resources/application.properties`：

```properties
db.username=root
db.password=你的密码
```

或用环境变量：`DB_USERNAME`、`DB_PASSWORD`、`DB_URL`。

### 3. 构建并部署

```bash
mvn clean package
```

把 `target/campus-trade.war` 复制到 Tomcat 的 `webapps/`，启动 Tomcat，访问：

```text
http://localhost:8080/campus-trade/
```

管理后台：

```text
http://localhost:8080/campus-trade/admin/index.html
```

> 没有 MySQL？使用 `mvn -Pdemo clean package` 构建内置 H2 的演示包，详见 [部署文档](docs/04-部署与测试.md#5-h2-演示模式本机没有-mysql)。

### 4. 演示账号

| 角色 | 邮箱 | 密码 |
|---|---|---|
| 管理员 | `admin@campus.local` | `Admin@123456` |
| 普通用户 | `lin@campus.local` | `123456` |
| 普通用户 | `chen@campus.local` | `123456` |
| 普通用户 | `wang@campus.local` | `123456` |

> 若未执行 `02_seed.sql`，应用首次启动会自动创建管理员和默认分类（见 `app.bootstrap.*`）。

---

## 🗂 项目结构

```text
campus-trade/
├── pom.xml
├── README.md / AGENTS.md / agent.md
├── docs/
│   ├── 01-项目架构.md          # 分层、流程、包结构、设计取舍
│   ├── 02-数据库设计.md        # ER、表结构、索引、状态机
│   ├── 03-API.md               # 前后端接口契约
│   └── 04-部署与测试.md        # 环境、部署、冒烟、排错
├── sql/
│   ├── 00_drop.sql / 01_schema.sql / 02_seed.sql
│   └── h2-seed.sql
├── src/main/java/com/campus/trade/
│   ├── common/  config/  model/  dto/  dao/  service/  util/
│   └── web/{BaseServlet, filter, servlet}
├── src/main/webapp/
│   ├── index.html / login.html / register.html / item.html
│   ├── publish.html / user.html / 404.html
│   ├── admin/index.html
│   ├── css/  js/  assets/
│   └── WEB-INF/web.xml
├── src/test/java/…             # JUnit 5 测试 + H2
└── src/test/resources/schema-h2.sql
```

---

## 🏛 架构说明

```text
浏览器（HTML + JS + fetch）
        │  JSON / Authorization: Bearer
        ▼
Encoding → CORS → Auth → Admin 过滤器
        ▼
Servlet（Controller：路由、参数、登录态）
        ▼
Service（业务校验、权限、事务）
        ▼
DAO（原生 JDBC + PreparedStatement）
        ▼
Druid 连接池 → MySQL
```

- **MVC**：Model = `model` + `dto`，View = `webapp` 静态页面，Controller = `web/servlet`。
- **前后端分离**：后端只返回 JSON；前端静态文件可独立部署到 Nginx，通过 CORS 跨域调用。
- **事务**：`Db.inTransaction` 统一提交/回滚，DAO 显式接收 `Connection`。
- **鉴权**：JWT + `AuthFilter`（每次请求加载用户状态）+ `AdminFilter`，Service 再做资源属主校验。
- 详细设计见 [项目架构文档](docs/01-项目架构.md)。

---

## 🗄 数据库设计

8 张表：`users`、`categories`、`items`、`item_images`、`favorites`、`email_codes`、`third_party_accounts`、`audit_logs`。

核心设计：

- 交易状态 `items.status` 与审核状态 `items.audit_status` 分离；
- 公开列表只展示 `APPROVED + ON_SALE`；
- `favorites(user_id,item_id)` 唯一索引防重复收藏；
- `items.favorite_count` 冗余计数，收藏/取消时同事务重算；
- 所有管理员操作写入 `audit_logs`。

完整字段、索引、状态机与示例 SQL 见 [数据库设计文档](docs/02-数据库设计.md)。

---

## 🔌 API

统一响应：

```json
{ "code": 0, "message": "ok", "data": {} }
```

- 认证：`/api/auth/*`
- 物品：`/api/items/*`
- 收藏：`/api/favorites/*`
- 分类：`/api/categories`
- 上传：`/api/upload`、`/uploads/*`
- 后台：`/api/admin/*`

完整接口、字段、错误码见 [API 文档](docs/03-API.md)。

---

## ✅ 测试

```bash
mvn test
```

当前共 **28 个测试**，覆盖：

- 密码哈希与校验、JWT 签发/篡改、参数校验
- 注册 / 登录 / 禁用 / 改密 / 验证码找回
- 发布 → 审核 → 列表 → 详情 → 收藏 → 编辑 → 上下架 → 删除
- 越权编辑、重复收藏、状态冲突、驳回必填原因
- 后台统计、用户保护规则、分类 CRUD、审计日志

测试使用 H2 内存库，不依赖本机 MySQL。

---

## 📚 文档导航

| 文档 | 内容 |
|---|---|
| [项目架构](docs/01-项目架构.md) | 技术选型、分层、请求流程、安全、扩展方向 |
| [数据库设计](docs/02-数据库设计.md) | ER 图、表结构、索引、状态机、一致性 |
| [API 接口](docs/03-API.md) | 前后端契约、请求响应示例、错误码 |
| [部署与测试](docs/04-部署与测试.md) | MySQL/Tomcat/H2、冒烟测试、排错 |
| [AGENTS.md](AGENTS.md) | 给 AI 代理/新成员的开发约定与流程 |

---

## 🔐 安全说明

- 密码使用 PBKDF2-HMAC-SHA256（12 万次迭代 + 随机盐），不存明文；
- 所有 SQL 使用 `PreparedStatement`；
- 上传文件做扩展名、大小、目录穿越校验；
- 管理员接口双重保护（Filter + Service 约束）；
- 生产部署前请务必修改 `app.jwt.secret`、关闭 `app.mail.dev-mode`、收紧 CORS、配置 HTTPS。

---

## ⚠️ 已知限制

- 未实现站内聊天 / 下单支付，交易通过线下当面完成；
- 微信 / QQ 绑定需要自行申请开放平台并配置 `oauth.*`，否则显示“未配置”；
- 邮箱验证码默认开发模式返回给前端，生产需接入真实邮件服务；
- 登录接口暂未做失败次数锁定，生产建议在网关或 Service 增加限流；
- 图片存储在本地上传目录，生产建议替换为对象存储。

---

## 📄 License

[MIT License](./License)
