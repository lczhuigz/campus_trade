# 校园二手交易平台 · API 接口文档

- 版本：v1.0
- 基础路径：`/api`（实际部署时带上下文，如 `http://localhost:8080/campus-trade/api`）
- 数据格式：`application/json; charset=UTF-8`
- 认证方式：JWT，请求头 `Authorization: Bearer <token>`
- 时间格式：`yyyy-MM-dd HH:mm:ss`

---

## 1. 通用约定

### 1.1 统一响应

```json
{
  "code": 0,
  "message": "ok",
  "data": {}
}
```

| 字段 | 类型 | 说明 |
|---|---|---|
| code | int | `0` 成功；失败时与 HTTP 状态码一致 |
| message | string | 提示信息，前端可直接展示 |
| data | any | 业务数据，失败时为 `null` |

### 1.2 错误码

| HTTP / code | 含义 |
|---|---|
| 400 | 参数校验失败 / 验证码错误 |
| 401 | 未登录 / token 失效 / 密码错误 |
| 403 | 无权限 / 账号被禁用 |
| 404 | 资源不存在 / 已下架 |
| 409 | 冲突（邮箱已注册、名称重复、状态不允许） |
| 429 | 请求过于频繁（验证码） |
| 500 | 服务器内部错误 |
| 503 | 第三方服务未配置或不可用 |

### 1.3 分页

请求参数：`page`（从 1 开始，默认 1）、`size`（默认 12，最大 50）。

```json
{
  "list": [],
  "total": 23,
  "page": 1,
  "size": 12,
  "totalPages": 2
}
```

### 1.4 枚举

| 字段 | 取值 |
|---|---|
| 用户角色 role | `USER` / `ADMIN` |
| 用户状态 status | `ACTIVE` / `DISABLED` |
| 物品状态 status | `ON_SALE` 在售 / `SOLD` 已售出 / `OFF_SHELF` 已下架 |
| 审核状态 auditStatus | `PENDING` 待审核 / `APPROVED` 已通过 / `REJECTED` 已驳回 |
| 成色 conditionLevel | `NEW` 全新 / `LIKE_NEW` 几乎全新 / `GOOD` 成色良好 / `FAIR` 正常使用 |
| 验证码用途 purpose | `REGISTER` / `RESET` |
| 第三方平台 | `WECHAT` / `QQ` |

---

## 2. 数据结构

### 2.1 User

```json
{
  "id": 2,
  "email": "lin@campus.local",
  "nickname": "林小满",
  "avatar": null,
  "phone": "13811112222",
  "campus": "东校区",
  "role": "USER",
  "status": "ACTIVE",
  "emailVerified": true,
  "lastLoginAt": "2026-12-01 19:00:00",
  "createdAt": "2026-10-17 10:00:00",
  "updatedAt": "2026-12-01 19:00:00"
}
```

> `passwordHash` 永不返回。

### 2.2 Item

```json
{
  "id": 2,
  "userId": 3,
  "categoryId": 1,
  "title": "iPad 第 9 代 64G 深空灰 带笔",
  "description": "去年买的 iPad 9……",
  "price": 1350.00,
  "originalPrice": 2499.00,
  "conditionLevel": "GOOD",
  "campus": "西校区",
  "location": "一食堂门口",
  "coverImage": "/assets/covers/laptop.svg",
  "status": "ON_SALE",
  "auditStatus": "APPROVED",
  "auditRemark": null,
  "viewCount": 342,
  "favoriteCount": 28,
  "createdAt": "2026-11-30 12:00:00",
  "updatedAt": "2026-11-30 12:00:00",
  "sellerNickname": "陈屿",
  "sellerAvatar": null,
  "categoryName": "数码电子",
  "favorited": false,
  "images": [
    { "id": 2, "itemId": 2, "url": "/assets/covers/laptop.svg", "sortOrder": 0 }
  ]
}
```

> 图片地址以 `/uploads/` 或 `/assets/` 开头时，前端需要拼接应用上下文路径（context path）。

### 2.3 Category

```json
{ "id": 1, "name": "数码电子", "icon": "💻", "sortOrder": 10, "status": "ENABLED", "createdAt": "2026-11-01 10:00:00", "itemCount": 12 }
```

### 2.4 AuditLog

```json
{ "id": 1, "adminId": 1, "adminNickname": "平台管理员", "action": "ITEM_AUDIT", "targetType": "ITEM", "targetId": 2, "detail": "审核通过：iPad 第 9 代", "ip": "127.0.0.1", "createdAt": "2026-11-30 12:30:00" }
```

---

## 3. 认证接口 `/api/auth`

### 3.1 注册

`POST /api/auth/register`

```json
{ "email": "student@campus.edu.cn", "password": "Passw0rd", "nickname": "新同学", "code": "123456" }
```

- `code` 仅在服务端开启 `app.register.require-email-code=true` 时必填。
- 密码 8-32 位，必须同时包含字母和数字。
- 成功返回 `LoginResult`：

```json
{ "token": "eyJ...", "user": { "id": 5, "email": "...", "nickname": "新同学", "role": "USER" } }
```

### 3.2 登录

`POST /api/auth/login`

```json
{ "email": "lin@campus.local", "password": "123456" }
```

成功返回 `LoginResult`；密码错误 401；账号禁用 403。

### 3.3 退出登录

`POST /api/auth/logout` → `data: null`（JWT 无状态，前端删除本地 token 即可）

### 3.4 当前用户

`GET /api/auth/me`（需登录）→ `User`

### 3.5 修改资料

`PUT /api/auth/me`（需登录）

```json
{ "nickname": "林小满", "phone": "13811112222", "campus": "东校区", "avatar": "/uploads/xxx.png" }
```

返回更新后的 `User`。

### 3.6 修改密码

`PUT /api/auth/password`（需登录）

```json
{ "oldPassword": "123456", "newPassword": "NewPass1" }
```

### 3.7 发送邮箱验证码

`POST /api/auth/email-code`

```json
{ "email": "student@campus.edu.cn", "purpose": "REGISTER" }
```

返回：

```json
{ "sent": true, "devCode": "482913", "expireMinutes": 10 }
```

- `purpose=REGISTER` 时邮箱已注册返回 409；`purpose=RESET` 时邮箱未注册返回 404。
- 同一邮箱 60 秒内重复发送返回 429。
- 开发模式（`app.mail.dev-mode=true`）会在 `devCode` 返回验证码，便于本地演示；生产环境应关闭并接入邮件服务。

### 3.8 邮箱找回密码

`POST /api/auth/password/reset`

```json
{ "email": "student@campus.edu.cn", "code": "482913", "newPassword": "NewPass1" }
```

### 3.9 第三方绑定

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/auth/oauth/bindings` | 返回微信 / QQ 的配置与绑定状态（需登录） |
| GET | `/api/auth/oauth/{provider}/authorize` | 返回 `{ "url": "..." }`，前端 `window.open` 打开（需登录） |
| GET | `/api/auth/oauth/{provider}/callback` | OAuth 回调（服务端直接返回 HTML 页面） |
| DELETE | `/api/auth/oauth/{provider}` | 解绑（需登录） |

`provider` 取 `wechat` 或 `qq`。绑定状态示例：

```json
[
  { "provider": "WECHAT", "providerName": "微信", "configured": false, "bound": false, "nickname": null, "avatar": null, "boundAt": null },
  { "provider": "QQ", "providerName": "QQ", "configured": false, "bound": false, "nickname": null, "avatar": null, "boundAt": null }
]
```

> 未配置开放平台参数时 `authorize` 返回 503，前端应展示“未配置”并禁用按钮。

---

## 4. 物品接口 `/api/items`

### 4.1 物品列表（公开）

`GET /api/items`

| 参数 | 类型 | 说明 |
|---|---|---|
| keyword | string | 标题 / 描述模糊搜索 |
| categoryId | long | 分类 |
| minPrice / maxPrice | decimal | 价格区间 |
| condition | string | 成色 |
| campus | string | 校区（模糊） |
| sort | string | `latest`（默认）/ `price_asc` / `price_desc` / `popular` |
| page / size | int | 分页 |

只返回 `auditStatus=APPROVED` 且 `status=ON_SALE` 的物品。登录时返回的 `favorited` 表示当前用户是否收藏。

### 4.2 物品详情

`GET /api/items/{id}`

- 已通过且在售：任何人可看，浏览量 +1。
- 待审核 / 已驳回 / 已下架：仅发布者本人或管理员可看（否则 404）。

### 4.3 发布物品

`POST /api/items`（需登录）

```json
{
  "title": "九成新 iPad 平板",
  "description": "这是一段不少于 10 个字的物品描述……",
  "categoryId": 1,
  "price": 1280.00,
  "originalPrice": 2499.00,
  "conditionLevel": "GOOD",
  "campus": "西校区",
  "location": "一食堂门口",
  "coverImage": "/uploads/xxx.jpg",
  "images": ["/uploads/xxx.jpg", "/uploads/yyy.jpg"]
}
```

- `title` 4-60 字，`description` 10-2000 字，`images` 最多 5 张。
- 发布后 `auditStatus=PENDING`，审核通过后才进入公开列表。
- 成功返回创建后的 `Item`。

### 4.4 编辑物品

`PUT /api/items/{id}`（需登录，仅发布者或管理员）

请求体同发布。编辑后审核状态重置为 `PENDING`；已售出物品不可编辑（409）。`images` 传 `null` 表示保留原图，传数组则整体替换。

### 4.5 修改物品状态

`PUT /api/items/{id}/status`（需登录，仅发布者或管理员）

```json
{ "status": "SOLD" }
```

- 只有审核通过（`APPROVED`）才能设为 `ON_SALE`，否则 409。
- 管理员可强制下架 / 上架 / 标记售出。

### 4.6 删除物品

`DELETE /api/items/{id}`（需登录，仅发布者或管理员）

### 4.7 我的发布

`GET /api/items/mine?status=&page=&size=`（需登录）

返回当前用户的全部物品（含待审核、已驳回、已售出）。

---

## 5. 收藏接口 `/api/favorites`

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/favorites?page=&size=` | 我的收藏（分页，元素为 `Item`，`favorited=true`） |
| GET | `/api/favorites/status?itemId=1` | `{ "favorited": true, "favoriteCount": 12 }` |
| POST | `/api/favorites/{itemId}` | 收藏，返回 `{ favorited, favoriteCount }` |
| DELETE | `/api/favorites/{itemId}` | 取消收藏 |

不能收藏自己的物品（400），只能收藏审核通过且在售的物品。

---

## 6. 分类接口

`GET /api/categories` → 启用中的分类数组（含 `itemCount`）。

---

## 7. 上传接口

`POST /api/upload`（需登录，`multipart/form-data`，字段名 `file`）

- 支持 `jpg/jpeg/png/webp/gif`，最大 5MB。
- 返回 `{ "url": "/uploads/xxxx.jpg" }`。

图片读取：`GET /uploads/{filename}`。

---

## 8. 管理后台接口 `/api/admin`（均需 ADMIN）

### 8.1 数据概览

`GET /api/admin/dashboard`

```json
{
  "userTotal": 4, "userActive": 4, "userToday": 1,
  "itemTotal": 10, "itemOnSale": 6, "itemPending": 1, "itemToday": 1,
  "favoriteTotal": 6,
  "categoryStats": [{ "name": "图书教材", "count": 2 }],
  "trend": [{ "date": "2026-11-25", "items": 1, "users": 0 }]
}
```

### 8.2 用户管理

| 方法 | 路径 | 请求体 | 说明 |
|---|---|---|---|
| GET | `/api/admin/users?keyword=&status=&role=&page=&size=` | - | 用户分页 |
| GET | `/api/admin/users/{id}` | - | 用户详情 |
| PUT | `/api/admin/users/{id}/status` | `{ "status": "DISABLED" }` | 禁用 / 启用 |
| PUT | `/api/admin/users/{id}/role` | `{ "role": "ADMIN" }` | 修改角色 |
| PUT | `/api/admin/users/{id}/password` | `{ "newPassword": "Reset123" }` | 重置密码 |

约束：不能禁用自己；不能修改自己的角色；至少保留一个可用管理员。

### 8.3 物品管理

| 方法 | 路径 | 请求体 | 说明 |
|---|---|---|---|
| GET | `/api/admin/items?keyword=&auditStatus=&status=&categoryId=&page=&size=` | - | 全部物品分页 |
| PUT | `/api/admin/items/{id}/audit` | `{ "auditStatus": "APPROVED", "remark": null }` | 审核；驳回时 remark 必填 |
| PUT | `/api/admin/items/{id}/status` | `{ "status": "OFF_SHELF" }` | 强制上下架 |
| DELETE | `/api/admin/items/{id}` | - | 删除物品 |

### 8.4 分类管理

| 方法 | 路径 | 请求体 |
|---|---|---|
| GET | `/api/admin/categories` | - |
| POST | `/api/admin/categories` | `{ "name": "运动户外", "icon": "🏸", "sortOrder": 60, "status": "ENABLED" }` |
| PUT | `/api/admin/categories/{id}` | 同上 |
| DELETE | `/api/admin/categories/{id}` | - |

分类下仍有物品时删除返回 409。

### 8.5 操作日志

`GET /api/admin/logs?action=&page=&size=`

返回 `AuditLog` 分页。常见 action：`ITEM_AUDIT`、`ITEM_STATUS`、`ITEM_DELETE`、`ITEM_UPDATE`、`USER_STATUS`、`USER_ROLE`、`USER_PASSWORD`、`CATEGORY_CREATE`、`CATEGORY_UPDATE`、`CATEGORY_DELETE`。
