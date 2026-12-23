# 接口规范（V1 骨架版）

- 统一前缀：`/api`
- 统一响应结构：

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

- 鉴权方式：登录后返回 JWT，前端在请求头携带 `Authorization: Bearer <token>`。
- 金额、订单状态、库存等关键字段以数据库为准，后端校验，不信任前端传入。
- 修改接口前需同步前后端负责人，并更新本文件。

## 状态码约定

| code | 含义 |
|------|------|
| 200 | 成功 |
| 400 | 参数错误 |
| 401 | 未登录 / token 失效 |
| 403 | 无权限 |
| 404 | 资源不存在 |
| 500 | 服务器错误 |

## 接口清单

### 认证

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/auth/register | 学生注册 |
| POST | /api/auth/register/merchant | 商家注册 |
| POST | /api/auth/login | 登录并返回令牌 |
| GET | /api/auth/info | 获取当前登录用户 |

#### POST /api/auth/register/merchant

商家注册：角色由后端固定为 `MERCHANT`（请求体不接受 `role` 字段），密码仅存 BCrypt 密文；注册成功后自动创建一条 `audit_status=PENDING` 的 `merchant` 记录，需管理员调用 `/api/admin/merchants/{id}/audit` 审核通过后方可正常营业。学生注册接口 `/api/auth/register` 保持不变。

请求字段与校验规则：

| 字段 | 类型 | 必填 | 校验规则 |
|------|------|------|----------|
| username | string | 是 | 3-50 字符，且用户名唯一 |
| password | string | 是 | 6-32 字符 |
| nickname | string | 否 | 最长 50 字符，为空时回填为 username |
| phone | string | 否 | 可为空；非空时必须为 11 位手机号（`^1\d{10}$`），为空时回填为 contactPhone |
| merchantName | string | 是 | 最长 100 字符 |
| contactPhone | string | 是 | 11 位手机号（`^1\d{10}$`） |

请求示例：

```json
{
  "username": "shop_zhang",
  "password": "123456",
  "nickname": "张老板",
  "phone": "",
  "merchantName": "一食堂·张记炒饭",
  "contactPhone": "13800000000"
}
```

响应示例（复用 `UserInfo` 结构）：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 3,
    "username": "shop_zhang",
    "nickname": "张老板",
    "phone": "13800000000",
    "role": "MERCHANT"
  }
}
```

失败场景（`code=400`）：用户名已存在、`merchantName`/`contactPhone` 缺失、`contactPhone` 非 11 位等。

### 店铺

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/shops | 店铺列表 |
| GET | /api/shops/{id} | 店铺详情 |

学生端店铺展示与下单规则：

- 展示条件：所属商家入驻审核为 `APPROVED`、已创建店铺、商家账号启用、`adminControlStatus=NORMAL`。商家自行打烊（`businessStatus=CLOSED`）仍会在列表与详情中展示，并返回 `CLOSED` 供前端显示“已打烊”，学生可查看店铺与菜品但不能下单。
- 隐藏条件：管理员强制关闭（`FORCE_CLOSED`）或商家审核/账号状态异常时，列表不返回该店铺，详情/菜品列表/菜品详情按 `404` 处理。
- 加购与下单条件：在展示条件基础上还必须 `businessStatus=OPEN`；商家自行打烊时返回 `code=400`「店铺已打烊，暂不接单」。创建订单时后端会再次校验，不能依赖前端隐藏或禁用按钮。
- AI 推荐候选仅包含当前可接单（营业中且满足展示条件）的店铺菜品。

> 相关数据迁移脚本：`docs/migrations/2026-12-20-merchant-shop-upgrade.sql`（幂等，包含 `shop.admin_control_status`、`shop.admin_control_reason`、店铺商家唯一索引与 `merchant_shop_change_request` 表）。

### 菜品

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/shops/{id}/products | 指定店铺菜品列表 |
| GET | /api/products/{id} | 菜品详情 |

菜品对象字段：

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | Long | 菜品 id |
| `shopId` | Long | 所属店铺 id |
| `categoryId` | Long | 所属分类 id |
| `name` | String | 菜品名称 |
| `description` | String | 菜品介绍 |
| `image` | String | 图片地址（可填 `/images/products/...` 本地路径、外链 URL 或 Base64 dataURL，最长 2,000,000 字符） |
| `spicyLevel` | Integer | 辣度：0 不辣（默认）1 微辣 2 中辣 3 超辣 |
| `price` | BigDecimal | 价格 |
| `stock` | Integer | 库存 |
| `sales` | Integer | 累计销量 |
| `status` | Integer | 状态：1 上架 0 下架 |
| `avgRating` | Double | 平均评分（review 表按菜品聚合，仅学生端列表/详情返回，无评价时为空） |
| `reviewCount` | Long | 评价条数（同上，无评价时为空） |

> 新增/修改菜品时传入 `spicyLevel`；不传默认 0（不辣），后端会校验取值仅在 0-3 之间。

### 购物车

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/cart | 查询当前用户购物车 |
| POST | /api/cart/items | 添加购物车商品 |
| PUT | /api/cart/items/{id} | 修改商品数量 |
| DELETE | /api/cart/items/{id} | 删除购物车商品 |

### 订单与支付

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/orders | 创建订单 |
| GET | /api/orders | 当前用户订单列表 |
| GET | /api/orders/{id} | 订单详情 |
| POST | /api/orders/{id}/cancel | 取消待支付订单 |
| POST | /api/orders/{id}/pay | 模拟支付 |
| POST | /api/orders/{id}/confirm | 确认订单完成（仅已完成订单，幂等） |
| POST | /api/orders/{id}/review | 提交订单评价（按菜品逐项评分，每单一次） |

### 商家

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/merchant/products | 商家菜品列表 |
| POST | /api/merchant/products | 新增菜品 |
| PUT | /api/merchant/products/{id} | 修改菜品 |
| PUT | /api/merchant/products/{id}/status | 菜品上下架 |
| DELETE | /api/merchant/products/{id} | 删除菜品（物理删除，订单明细用快照不受影响，购物车引用同步清理） |
| GET | /api/merchant/orders | 商家订单列表 |
| POST | /api/merchant/orders/{id}/accept | 接单 |
| POST | /api/merchant/orders/{id}/reject | 拒单 |
| POST | /api/merchant/orders/{id}/prepare | 开始制作 |
| POST | /api/merchant/orders/{id}/complete | 完成订单 |
| GET | /api/merchant/onboarding | 商家入驻与开店引导状态 |
| PUT | /api/merchant/onboarding/reapply | 入驻被驳回后重新提交申请 |
| POST | /api/merchant/shops | 首次创建店铺（按类型初始化模板菜品，初始打烊） |
| GET | /api/merchant/shop | 查询当前商家店铺（含控制/营业状态） |
| PUT | /api/merchant/shop/status | 商家开启/关闭营业（强制关闭时禁止开店） |
| GET | /api/merchant/shop-types | 可用店铺类型列表 |
| GET | /api/merchant/shop/profile | 店铺资料页（正式资料 + 最新修改申请状态） |
| POST | /api/merchant/shop/change-requests | 提交店铺资料修改申请 |

#### 商家入驻与开店引导

`GET /api/merchant/onboarding` 返回单一状态机 `state`，优先级与含义：

| state | 含义 | 前端引导 |
|-------|------|----------|
| `DISABLED` | 商家账号已停用 | 提示账号停用，阻断开店与资料操作 |
| `PENDING_AUDIT` | 入驻申请待审核 | 展示等待审核状态，禁止创建店铺 |
| `REJECTED` | 入驻申请被驳回 | 展示驳回原因，允许重新提交申请 |
| `NO_SHOP` | 审核通过但尚未创建店铺 | 展示首次开店引导与创建表单 |
| `SHOP_READY` | 审核通过且店铺已创建 | 进入商家工作台 |

兼容既有数据：已审核通过且已建店的历史商家直接返回 `SHOP_READY`；不会自动创建空默认店铺。

`PUT /api/merchant/onboarding/reapply`：仅 `REJECTED` 状态允许；body 可选 `merchantName`、`contactPhone`（最长分别 100/20），传入时更新并条件更新 `REJECTED → PENDING`。

`POST /api/merchant/shops`：仅审核通过、账号启用且当前无店铺的商家可调用；请求字段 `shopName`（必填，≤100）、`shopType`（必填，取值 `RICE/NOODLE/MALATANG/LIGHT/DRINK/SNACK`）、`description`（≤500）、`logo`（Base64 dataURL 或路径，≤4,000,000 字符）、`address`（必填，≤255）、`deliveryFee`（0–20，默认 3.00）、`deliveryEnabled`/`pickupEnabled`（至少一个为 true，缺省 true）。创建后按 `shopType` 初始化分类与模板菜品，初始 `businessStatus=CLOSED`、`adminControlStatus=NORMAL`；同一商家重复创建返回 `code=400`「已创建过店铺，请勿重复提交」。响应为 `ShopView`（含 `id/shopName/logo/businessStatus/adminControlStatus/adminControlReason/categories/products` 等）。

`GET /api/merchant/shop`：未创建店铺时 `data=null`；否则返回 `ShopView`。

`PUT /api/merchant/shop/status`：body `{ "businessStatus": "OPEN" | "CLOSED" }`。商家打烊始终允许；管理员强制关闭（`adminControlStatus=FORCE_CLOSED`）时开店返回 `code=400`，消息包含「店铺已被管理员强制关闭，无法开店：原因」；使用条件更新防并发。

`GET /api/merchant/shop-types`：返回 `[{ "code": "RICE", "name": "盖饭简餐", "description": "..." }, ...]`。

#### 店铺资料修改申请

`GET /api/merchant/shop/profile` 返回正式资料 `shopName/description/logo/address/deliveryFee/deliveryEnabled/pickupEnabled`、营业与管控状态 `businessStatus/adminControlStatus/adminControlReason`、`canSubmit`、`pending`、`latestRequest`（最近一次申请，无则为 `null`）。`latestRequest` 含 `id/auditStatus/rejectReason/auditorId/auditTime/createTime/updateTime/oldData/newData/changedFields`，其中 `changedFields` 为 `[{ "field": "shopName", "label": "店铺名称", "oldText": "...", "newText": "..." }]`，覆盖字段：`shopName/description/logo/address/deliveryFee/deliveryEnabled/pickupEnabled`。

`POST /api/merchant/shop/change-requests`：body 字段与店铺资料一致（`shopName`、`address`、`deliveryFee`、`deliveryEnabled`、`pickupEnabled` 必填，`deliveryEnabled`/`pickupEnabled` 至少一个为 true；`description`、`logo` 可选）。规则：

- 仅可修改自己的店铺；无店铺返回 `code=400`。
- 提交仅写入 `merchant_shop_change_request`（`auditStatus=PENDING`，保存 `old_data`/`new_data` JSON 快照），不修改 `shop` 正式资料。
- 无任何字段差异返回 `code=400`「店铺资料未发生变更」。
- 同一店铺存在 `PENDING` 申请时禁止再次提交，返回 `code=400`「已有待审核的修改申请，请等待审核结果」；数据库通过 `pending_shop_id` 生成列唯一索引保证并发安全。
- 驳回后允许重新提交新申请；审核通过后正式资料、申请状态、审核人、审核时间在同一事务内更新。

申请状态：`PENDING` 待审核 / `APPROVED` 已通过 / `REJECTED` 已驳回；驳回原因最长 500 字。

### 管理端（仅 ADMIN 角色）

登录后需携带 JWT；非 ADMIN 角色访问返回 `code=403`。列表接口返回 MyBatis-Plus `Page` 结构（`records` / `total` / `current` / `size` / `pages`），单页上限 50。

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/admin/users | 用户分页查询，参数 `keyword`（账号/昵称/手机号）、`role`、`status`、`page`、`size` |
| PUT | /api/admin/users/{id}/status | 启用/停用账号，body `{ "status": 1 }`；管理员账号不允许停用 |
| GET | /api/admin/merchants | 商家分页查询，参数 `keyword`（商家/店铺/电话）、`auditStatus`、`page`、`size` |
| PUT | /api/admin/merchants/{id}/audit | 入驻审核，body `{ "auditStatus": "APPROVED" \| "REJECTED", "rejectReason": "..." }`；驳回时 `rejectReason` 必填并同步关店，通过时清空 `rejectReason` |
| PUT | /api/admin/merchants/{id}/shop-status | 营业状态控制，body `{ "businessStatus": "CLOSED" }`；仅已通过审核且已创建店铺的商家可操作；强制关闭期间禁止设为 `OPEN` |
| PUT | /api/admin/merchants/{id}/shop-control | 管理员强制关闭/解除强制关闭店铺，body `{ "action": "FORCE_CLOSE" \| "RELEASE", "reason": "..." }` |
| GET | /api/admin/shop-change-requests | 店铺资料修改申请分页查询，参数 `keyword`（商家/电话/店铺名）、`auditStatus`（PENDING/APPROVED/REJECTED）、`page`、`size` |
| GET | /api/admin/shop-change-requests/{id} | 店铺资料修改申请详情（含前后快照、差异项、审核人与时间） |
| PUT | /api/admin/shop-change-requests/{id}/audit | 资料修改审核，body `{ "auditStatus": "APPROVED" \| "REJECTED", "rejectReason": "..." }` |
| GET | /api/admin/pending-summary | 待审核任务数量汇总，返回 `{ "merchantPending", "shopChangePending", "reportPending", "total" }`，按商家入驻 / 店铺资料修改 / 店铺举报三类队列实时统计 `PENDING` 数量，用于管理端菜单角标与铃铛红点 |
| GET | /api/admin/logs | 操作日志分页查询，参数 `action`（USER_STATUS/AUDIT_MERCHANT/SHOP_STATUS/SHOP_CONTROL/AUDIT_SHOP_CHANGE）、`page`、`size`，按 id 倒序 |

商家审核接口规则：

- `auditStatus` 仅允许 `APPROVED` / `REJECTED`；与当前状态相同时返回 `code=400`「商家已处于该审核状态」。
- 驳回（`REJECTED`）时 `rejectReason` 去空格后必须非空，否则返回 `code=400`「驳回时必须填写驳回原因」；最长 200 字。
- 通过（`APPROVED`）时忽略并清空 `rejectReason`。
- 驳回时该商家所有店铺的 `business_status` 置为 `CLOSED`。
- 写接口均为「读取旧值 → 条件 UPDATE」防并发，条件列被并发修改时返回 `code=400`「状态已变更，请刷新后重试」。

店铺营业状态与强制管控规则：

- 店铺表新增 `admin_control_status`（`NORMAL` 正常 / `FORCE_CLOSED` 管理员强制关闭，默认 `NORMAL`）与 `admin_control_reason`（强制关闭原因）。
- `FORCE_CLOSE`：`reason` 去空格后必填（最长 255 字），否则 `code=400`；成功后将店铺置为 `businessStatus=CLOSED`、`adminControlStatus=FORCE_CLOSED`、记录原因；商家端开店请求会被后端拒绝并返回明确原因。
- `RELEASE`：仅当前 `FORCE_CLOSED` 时可解除；解除后 `adminControlStatus=NORMAL`、`adminControlReason=NULL`，但 `businessStatus` 保持 `CLOSED`，不自动开店，由商家自行决定是否营业。
- 商家打烊（`CLOSED`）始终允许；商家接口不能覆盖管理员管控状态；`PUT /api/admin/merchants/{id}/shop-status` 在强制关闭期间同样禁止设为 `OPEN`。
- 强制关闭/解除操作写入 `admin_operation_log`：`action=SHOP_CONTROL`、`targetType=SHOP`、`targetId=店铺 id`。

店铺资料修改审核规则：

- 申请列表项字段：`id/merchantId/merchantName/contactPhone/shopId/shopName/auditStatus/rejectReason/changedFields/createTime/auditTime`；`changedFields` 为变更项标签数组。
- 详情在列表字段基础上增加 `businessStatus/adminControlStatus/adminControlReason`、`auditorId/auditorName`、`oldData/newData` 完整快照。
- 仅 `PENDING` 申请可审核；驳回时 `rejectReason` 去空格后必填（最长 500 字）；重复审核返回 `code=400`「该申请已审核，请勿重复操作」或并发冲突「申请状态已变更，请刷新后重试」。
- 通过（`APPROVED`）：同一事务内校验新快照、条件更新申请为 `APPROVED` 并写入审核人/时间、更新 `shop` 正式资料；店铺更新失败则整体回滚。
- 驳回（`REJECTED`）：保存驳回原因/审核人/时间，不修改 `shop` 正式资料。
- 审核通过/驳回写入 `admin_operation_log`：`action=AUDIT_SHOP_CHANGE`、`targetType=SHOP_CHANGE`、`targetId=申请 id`。

操作日志接口 `GET /api/admin/logs`：返回 `Page<AdminOperationLog>`，字段含 `id`、`operatorId`（操作人）、`action`、`targetType`、`targetId`、`detail`（如「驳回：原因」）、`createTime`；相关管理写接口成功后写入日志。

商家列表项结构（关联账号与店铺由后端补齐）：

```json
{
  "id": 1,
  "userId": 3,
  "username": "merchant1",
  "merchantName": "校园美食商家",
  "contactPhone": "13800000002",
  "auditStatus": "APPROVED",
  "rejectReason": null,
  "shopId": 1,
  "shopName": "一食堂·家常菜",
  "businessStatus": "OPEN",
  "adminControlStatus": "NORMAL",
  "adminControlReason": null,
  "createTime": "2026-12-11T10:00:00"
}
```

### AI（福小厨）

AI 点餐助手「福小厨」接口为「规则解析条件 + 查库打分」实现：未配置 `AI_API_KEY` 时返回 `source=RULE` 的本地推荐，模型可用时叠加 LLM 润色（`source=LLM`），任何失败自动降级，接口始终返回 200。候选菜品仅来自学生端可见店铺（商家已通过审核、账号启用、店铺已创建且营业中、管理员未强制关闭）。

`/api/ai/chat` 支持多轮对话：请求带相同 `sessionId` 会携带最近的历史上下文（指代消解/条件继承），不传则按单轮处理。

`/api/ai/chat` 在意图完全为空（无预算/口味/品类/忌辣）时不直接推荐，而是返回澄清追问（`data.clarify=true`、`products=[]`），追问轮同样写入会话历史，下一轮回答后正常推荐。

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/ai/recommend | 智能推荐（支持预算/口味/品类结构化条件） |
| POST | /api/ai/chat | 对话点餐（一句话解析条件并返回候选） |
| POST | /api/ai/chat/stream | 对话点餐流式版（SSE，事件见下） |
| GET | /api/ai/sessions | 当前用户 AI 会话列表（按最近消息倒序） |
| GET | /api/ai/sessions/{sessionId}/messages | 指定会话最近消息（正序，最多 50 条） |
| POST | /api/ai/generate-description | 生成菜品介绍（无模型时用模板兜底） |

#### POST /api/ai/chat

请求（`message` 必填，最多 200 字；`sessionId` 可选，多轮会话标识；`shopId` 可选限定店铺；`limit` 1–5，默认 3）：

```json
{ "message": "20 元以内，不要辣，想吃米饭，两份，不要香菜", "sessionId": "s-20261211-abcd" }
```

`data.intent` 字段说明：

| 字段 | 说明 |
|------|------|
| `budget` | 预算上限，null 不限 |
| `avoidSpicy` | 是否要求不辣（硬过滤） |
| `flavors` / `categories` | 归一化口味/品类偏好 |
| `quantity` | 数量 1-10，null 未提及；透出到 `products[].quantity`，前端按此数量加购 |
| `mealTime` | 时段：早餐/午餐/晚餐/夜宵；以关联品类加分方式参与推荐 |
| `excludes` | 排除食材（归一化）：香菜/葱/蒜/猪肉/牛肉/鸡肉/鸡蛋/海鲜；命中即硬过滤，不做降级 |

`data.products[]` 新增 `rating`（平均分 1-5，null 无评价）、`reviewCount`（评价条数）、`quantity`（加购数量，默认 1）。推荐打分 = 关键词命中分（名称 4/品类 3/描述 1）+ 评分加权 `round((avg-3)*2)`，排序仍为分数 → 销量 → 价格。

响应：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "reply": "按你的要求挑了 香菇滑鸡饭、蛋炒饭。都在售且有库存，可以直接加入购物车。",
    "source": "RULE",
    "intentSource": "RULE",
    "llmAvailable": false,
    "clarify": false,
    "sessionId": "s-20261211-abcd",
    "relaxed": false,
    "intent": {
      "rawText": "20 元以内，不要辣，想吃米饭，两份，不要香菜",
      "budget": 20,
      "avoidSpicy": true,
      "flavors": [],
      "categories": ["饭"],
      "quantity": 2,
      "mealTime": null,
      "excludes": ["香菜"]
    },
    "products": [
      {
        "id": 6,
        "name": "香菇滑鸡饭",
        "price": 14.00,
        "description": "香菇滑鸡，米饭松软，咸鲜入味",
        "image": null,
        "shopId": 1,
        "shopName": "一食堂·家常菜",
        "categoryName": "主食",
        "rating": 4.3,
        "reviewCount": 3,
        "quantity": 2,
        "reason": "¥14，预算内，不辣，符合饭偏好，评分 4.3（3 条），销量 320 份"
      },
      {
        "id": 1,
        "name": "蛋炒饭",
        "price": 12.00,
        "description": "粒粒分明，鸡蛋香浓郁",
        "image": null,
        "shopId": 1,
        "shopName": "一食堂·家常菜",
        "categoryName": "主食",
        "rating": 4.0,
        "reviewCount": 2,
        "quantity": 2,
        "reason": "¥12，预算内，不辣，符合饭偏好，评分 4.0（2 条）"
      }
    ]
  }
}
```

#### POST /api/ai/recommend

请求（`message` 与结构化字段可单独或组合传；`budget`>0、`taste`/`category` 各最多 20 字）：

```json
{ "budget": 20, "taste": "清淡", "category": "沙拉", "limit": 3 }
```

响应结构与 `/chat` 完全一致（`data.intent` 反映最终解析出的条件）。

#### POST /api/ai/chat/stream

请求体与 `/api/ai/chat` 完全一致；响应为 `text/event-stream`，按顺序可能出现以下事件（前端以 `done` 为最终态）：

```text
event: intent   data: {"intentSource":"RULE"}     // 意图解析完成（必达一次）
event: delta    data: {"text":"按你的要求挑了"}   // LLM 增量文本，0~N 次（未配置/失败时不推）
event: done     data: { ...AiChatResponse JSON }  // 必达，结构与 /chat 的 data 一致
event: error    data: {"message":"..."}           // 异常兜底（正常流程不出现）
```

LLM 不可用或调用失败时直接 `done` 返回规则话术，不影响点餐；澄清轮不推 `delta`。鉴权与 `/chat` 相同（需带 Bearer token）。

#### GET /api/ai/sessions 与 GET /api/ai/sessions/{sessionId}/messages

用于前端「切换页面/刷新后恢复历史对话」。助手消息的推荐卡片与澄清标记保存在 `ai_chat_log.meta`（JSON：`products`/`clarify`）；历史老数据无 meta，恢复为纯文本。

会话列表（`?limit=20`，最多 50，按最近消息倒序）：

```json
{ "code": 200, "data": [
  { "sessionId": "s-20261211-abcd", "lastMessage": "推荐清淡轻食沙拉…",
    "lastTime": "2026-12-18 10:00:00", "messageCount": 6 }
]}
```

会话消息（正序，最近 50 条）：

```json
{ "code": 200, "data": [
  { "role": "user", "content": "来份轻食沙拉", "createTime": "…", "products": [], "clarify": false },
  { "role": "assistant", "content": "推荐清淡…", "createTime": "…", "products": [ { "...同 AiRecommendation 结构..." } ], "clarify": false }
]}
```

仅返回当前登录用户自己的会话（按 `user_id` 隔离）。

#### POST /api/ai/generate-description

请求（`name` 必填，最多 50 字；`categoryId`/`categoryName`/`keywords` 可选）：

```json
{ "name": "脆皮炸鸡块", "categoryName": "小吃炸物", "keywords": "现炸、酥脆、微辣" }
```

响应：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "description": "脆皮炸鸡块选用当日新鲜食材，现炸、酥脆、微辣，口感稳定，是同学们复购率很高的选择。",
    "source": "RULE"
  }
}
```

### 经营统计

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/merchant/statistics/overview | 经营概览 |
| GET | /api/merchant/statistics/sales | 销售趋势 |
| GET | /api/merchant/statistics/products | 热销菜品 |

### 通用

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/health | 健康检查（骨架自带） |

## 订单状态

`PENDING_PAYMENT` 待支付 → `PENDING_ACCEPT` 待接单 → `PREPARING` 制作中 → `COMPLETED` 已完成；另有 `CANCELLED` 已取消、`REJECTED` 商家拒单。

学生确认完成与评价不改变状态机：商家完成后订单为 `COMPLETED`，学生可调用 `POST /api/orders/{id}/confirm` 写入确认时间（`confirmTime`），并调用 `POST /api/orders/{id}/review` 提交一次菜品级评价（`review` 表按 `product_id` 逐项写入，AI 推荐按菜品聚合平均分）。订单列表/详情返回 `confirmTime` 与 `reviewed` 字段。