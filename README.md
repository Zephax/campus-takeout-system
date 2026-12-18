# P10 校园外卖点餐系统

校园学生与周边商家的线上点餐平台，覆盖「浏览店铺 → 购物车 → 下单 → 模拟支付 → 商家处理订单」主流程，并提供 AI 推荐、AI 对话点餐、AI 菜品文案与经营数据看板等特色功能。

- 架构：前后端分离、模块化单体
- 团队：5 人 · 4 周 · 32 课时

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Spring Boot 3.2 · JDK 17 · MyBatis-Plus 3.5 · JWT (jjwt 0.12) · Knife4j 4.5 |
| 前端 | Vue 3 · Vite 5 · Element Plus 2.8 · Pinia · Vue Router 4 · Axios · ECharts 5 |
| 数据库 | MySQL 8（12 张表，金额统一 `DECIMAL(10,2)`） |

## 功能概览

| 端 | 功能 | 数据来源 |
|---|---|---|
| 学生端 | 注册登录、店铺列表与搜索、店铺详情与分类菜单、购物车增删改、下单、模拟支付、订单列表/详情/取消、AI 点餐助手 | 真实后端接口 |
| 商家端 | 经营看板（销售趋势、热销菜品、经营概览）、菜品管理、订单管理 | 看板走真实接口；菜品/订单管理为前端降级数据 |
| 管理端 | 用户管理、商家审核、营业状态控制 | 真实后端接口；降级层保留 |
| AI | 对话点餐、智能推荐、菜品文案生成 | 规则引擎；配置 `AI_API_KEY` 后叠加 LLM 润色 |

前端所有 API 封装统一经过 `withFallback(真实请求, 本地假数据)` 降级层，后端接口不可用时页面仍可演示，页面顶部会显示降级提示条。

## 目录结构

```
campus-takeout-system/
├── frontend/                     # Vue 3 前端工程
│   └── src/
│       ├── api/                  # auth/shop/product/cart/order/ai/merchant/admin + mock 降级数据
│       ├── components/           # EChart.vue（ECharts 封装）
│       ├── layouts/              # BasicLayout（侧边栏 + 顶栏骨架）
│       ├── router/               # 路由与登录守卫
│       ├── stores/               # Pinia（用户 token / 用户信息）
│       ├── utils/                # request.js（Axios）、format.js、demo.js
│       └── views/
│           ├── student/          # Home · ShopDetail · Cart · Orders · AiAssistant
│           ├── merchant/         # Home（看板）· Products · Orders
│           ├── admin/            # Users · Merchants
│           └── common/           # Login
├── backend/                      # Spring Boot 后端工程
│   └── src/main/
│       ├── java/com/campus/takeout/
│       │   ├── common/           # Result · ResultCode · BusinessException · GlobalExceptionHandler
│       │   ├── config/           # Cors · MybatisPlus · OpenApi
│       │   ├── security/         # JwtUtil · AuthInterceptor · WebSecurityConfig
│       │   ├── controller/       # HealthController
│       │   ├── user/  shop/  category/  product/  cart/  order/  payment/  ai/  statistics/
│       │   ├── merchant/         # 商家主体实体与 Mapper
│       │   └── admin/            # 管理端接口（用户管理 / 商家审核）
│       └── resources/
│           ├── application.yml           # 通用配置（不含真实密码）
│           └── application-local.yml.example  # 本机配置模板
├── docs/
│   ├── database.sql              # 建表 + 演示数据
│   ├── api.md                    # 接口规范
│   ├── git-workflow.md           # 分支与协作规范
│   └── onboarding.md             # 新人接入清单
└── README.md
```

## 快速开始

### 0. 环境要求

JDK 17 · Maven 3.9+ · Node.js 18+ · MySQL 8

### 1. 初始化数据库

```bash
# 脚本内含 CREATE DATABASE，会在本地创建 campus_takeout 库、12 张表与演示数据
mysql -uroot -p --default-character-set=utf8mb4 < docs/database.sql

# Windows PowerShell 不支持 < 重定向，可改用：
mysql -uroot -p --default-character-set=utf8mb4 -e "source docs/database.sql"
```

### 2. 配置并启动后端（端口 8080，统一前缀 `/api`）

```bash
cd backend

# 1) 生成本机配置（该文件已被 .gitignore 忽略，不会提交）
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
#    然后修改其中的 username / password 为本机 MySQL 账号密码

# 2) 显式激活 local profile（不激活则 local 配置完全不生效）
#    PowerShell:
$env:SPRING_PROFILES_ACTIVE='local'; mvn spring-boot:run
#    Bash / macOS / Linux:
SPRING_PROFILES_ACTIVE=local mvn spring-boot:run
```

启动成功的标志：日志出现 `The following 1 profile is active: "local"`，且 `GET http://localhost:8080/api/health` 返回 `code=200`、`status=UP`。

- 接口文档（Knife4j）：`http://localhost:8080/api/doc.html`
- `application-local.yml` 中建议保留 `hikari.connection-timeout: 3000`，数据库不可用时 3 秒内报错，避免默认 30 秒挂起

### 3. 启动前端（端口 5173）

```bash
cd frontend
npm install
npm run dev
# 打开 http://localhost:5173
```

前端通过 Vite 代理把 `/api` 转发到 `http://localhost:8080`。

### 4. 验收清单

- `GET /api/health` → `{"code":200,...,"status":"UP"}`
- 不带 token 访问 `/api/shops` → **HTTP 401**（鉴权生效）
- 用 `student1 / 123456` 登录 → 店铺列表出现「一食堂·家常菜」
- 加入购物车 → 结算（商品金额 + 配送费 = 应付金额）→ 提交订单 → 模拟支付 → 订单变为「待接单」

## 演示账号

| 账号 | 密码 | 角色 |
|---|---|---|
| admin | 123456 | 平台管理员 |
| student1 | 123456 | 学生 |
| merchant1 | 123456 | 商家 |

密码在 `docs/database.sql` 中已写入 `123456` 对应的有效 BCrypt 哈希，导入后可直接登录。若自行改过库，请用 `POST /api/auth/register` 重新注册。

## AI 配置（可选）

AI 相关配置全部通过环境变量注入，仓库内不含任何密钥：

| 环境变量 | 说明 | 默认值 |
|---|---|---|
| `AI_API_KEY` | 大模型密钥，**留空则只跑本地规则推荐** | 空 |
| `AI_BASE_URL` | OpenAI 兼容接口地址 | `https://api.openai.com/v1` |
| `AI_MODEL` | 模型名 | `gpt-4o-mini` |
| `AI_TIMEOUT` | 调用超时 | `5s` |
| `AI_INTENT_MODE` | 意图解析模式：`RULE_ONLY` / `RULE_FIRST` / `LLM_FIRST` | `RULE_FIRST` |
| `AI_HISTORY_SIZE` | 多轮对话最多携带的历史条数 | `6` |
| `AI_HISTORY_RETENTION_DAYS` | 对话日志保留天数，`<=0` 不清理 | `30` |

大模型调用失败或未配置时自动降级为规则筛选结果，不会阻断点餐流程。

## 统一约定

- 接口统一前缀 `/api`，统一响应 `{ code, message, data }`
- 金额使用 `DECIMAL(10,2)` / `BigDecimal`，**由后端计算**，不信任前端传入的明细或总价
- 下单请求体只含 `shopId / deliveryType / address / remark`，菜品明细一律从购物车读取
- 库存扣减使用条件 UPDATE（`stock >= quantity AND status = 1`）作为并发兜底，取消待支付订单时回补库存与销量
- 订单明细写入快照（`product_name / price / subtotal`），后续菜品改价不影响历史订单
- 权限必须由后端校验，前端路由守卫仅改善交互
- 鉴权失败必须返回真实 **HTTP 401**（而非 HTTP 200 + code 401），否则前端不会触发登出
- AI 密钥只放在后端环境变量 / 本地配置，禁止提交到 Git

## 分支与协作

详见 [docs/git-workflow.md](docs/git-workflow.md)。

- `main`：可交付版本，**受分支保护，需通过 PR 合并**
- `develop`：日常集成分支，可通过 PR 合并
- `feature/*`：成员各自的功能分支

当前所有功能已合入 `main`（含后端 user/shop/cart/order/payment/ai/statistics 与前端学生端、商家端、管理端页面）。

## 团队分工

| 成员 | 分支 | 负责范围 |
|---|---|---|
| A | feature/user-auth | 后端 common / config / security / user / shop，公共规范与集成 |
| B | feature/cart-order | 后端 category / product / cart / order / payment |
| C | feature/student-ui | 前端学生端页面 |
| D | feature/student-ui（与 C 同一分支提交） | 前端商家端 / 管理员端页面、ECharts 图表接入 |
| E | feature/ai-statistics | 后端 ai / statistics 模块 |

## 已知限制

- 管理端已接入 `/api/admin/**` 真实接口（用户管理 / 商家审核 / 营业状态）；商家端「菜品管理 / 订单管理」仍缺少对应后端接口，页面以降级数据呈现
- 前端主包体积约 1.2 MB（gzip 约 400 kB），尚未做路由级 `manualChunks` 拆分
- 订单状态推进（接单 / 拒单 / 制作 / 完成）目前只在数据库与 `OrderStatus` 枚举中定义，缺少商家侧接口

## 常见问题

| 现象 | 原因与处理 |
|---|---|
| 业务接口长时间无响应、前端报 `timeout of 10000ms exceeded` | 数据库未连通。查看后端日志中的 `Access denied` / `HikariPool` 行，核对 `application-local.yml` 账号密码与库名 |
| 接口返回 HTTP 200 但 `code=500` | 异常被 `GlobalExceptionHandler` 包装，需看后端日志中的堆栈定位真实原因 |
| 修改 `application-local.yml` 后不生效 | 没有激活 profile。启动命令必须带 `SPRING_PROFILES_ACTIVE=local` |
| 前端 401 后不断跳登录页 | token 失效或后端未返回真实 HTTP 401，检查 `AuthInterceptor` 与 `request.js` |
| 前端 404 / 跨域 | 确认后端已在 8080 启动；前端统一走 Vite 代理 `/api` |
| 登录提示「用户名或密码错误」 | 数据库演示哈希被改动过，改用 `POST /api/auth/register` 注册新账号 |
