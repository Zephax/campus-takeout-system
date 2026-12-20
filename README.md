# P10 校园外卖点餐系统

校园学生与周边商家的线上点餐平台，覆盖「浏览店铺 → 购物车 → 下单 → 模拟支付 → 商家处理订单」主流程，并提供福小厨 AI 点餐、智能推荐、AI 菜品文案与经营数据看板等特色功能。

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
| 学生端 | 注册登录、店铺列表与搜索、店铺详情与分类菜单、购物车增删改、下单、模拟支付、订单列表/详情/取消、确认完成与菜品级评价、福小厨 AI 点餐助手（对话/推荐/会话恢复） | 真实后端接口 |
| 商家端 | 商家入驻申请、开店创建（菜单模板）、营业状态与配送/自取设置、经营看板（销售趋势、热销菜品、概览）、菜品管理（增删改、上下架、辣度、图片、AI 文案）、订单管理（接单/拒单/制作/完成） | 真实后端接口；降级层保留 |
| 管理端 | 用户管理（查询、启用/停用）、商家审核与营业状态控制、操作日志 | 真实后端接口；降级层保留 |
| AI（福小厨） | 对话点餐（含 SSE 流式）、智能推荐（跨店、评分加权）、菜品文案生成、会话持久化 | 规则引擎；配置 `AI_API_KEY` 后叠加 LLM 润色 |

前端所有 API 封装统一经过 `withFallback(真实请求, 本地假数据)` 降级层：

- **真实模式**：请求失败且属于接口不可用（断网 / 404 / 5xx）时，自动降级为本地假数据并提示，页面顶部显示降级提示条；业务错误（400/401/403 且后端明确返回 message）不降级，照常抛出。
- **演示模式**：登录页「项目演示入口」无需连接后端，以学生身份进入，所有接口直接返回本地模拟数据（不发真实请求，购物车与订单保存在 `localStorage`），学生端顶部导航栏显示「演示模式」标识。
- 学生端、商家端、管理端均已接入真实接口；演示用假数据与订单状态流转见 `frontend/src/api/mock.js`。

**界面风格**：整体为暖色外卖风（主色橙 `#ff7a00`、品牌黄 `#ffc300`）。学生端使用 `StudentLayout`（顶部导航 + 右下角「福小厨」悬浮入口，窄屏切换为底部 tabbar），商家端/管理端使用 `BasicLayout`（白底侧边栏 + 暖色激活态，固定宽度、平铺单层菜单）。学生端首页美食分类由真实菜品数据聚合为 6 个粗分类（主食、面食、小炒香锅、小吃炸物、汤粥、饮品轻食），自动换行展示，店铺详情页仍保留细分分类。登录/注册页采用左右分栏：左侧 `AuthBrand` 品牌展示区，右侧表单卡片，主题色与组件覆盖收敛在 `assets/auth.css` 的 `.auth-theme` 作用域内，不影响商家端/管理端。站名统一收敛在 `frontend/src/utils/constants.js` 的 `SITE_NAME`（当前品牌名「福享送」），改一处即可全站改名。

## 目录结构

```
campus-takeout-system/
├── frontend/                     # Vue 3 前端工程
│   └── src/
│       ├── api/                  # auth/shop/product/cart/order/ai/merchant/admin + mock.js 降级与演示数据
│       ├── assets/               # base.css · student.css · auth.css · logo 与登录页配图
│       ├── components/
│       │   ├── EChart.vue        # ECharts 封装
│       │   ├── common/           # AuthBrand.vue（登录/注册页品牌展示区）
│       │   └── student/          # FoodCard · FoodBanner · ShopCard · CategoryNav · CartBar · EmptyState
│       ├── layouts/              # StudentLayout（学生端顶部导航）· BasicLayout（商家/管理端侧边栏）
│       ├── router/               # 路由、登录守卫与角色越权拦截
│       ├── stores/               # Pinia（用户 token / 用户信息）
│       ├── utils/                # request.js（Axios）· demo.js · constants.js · category.js · format.js · image.js
│       └── views/
│           ├── student/          # Home · ShopDetail · Cart · Orders · AiAssistant
│           ├── merchant/         # Home（看板）· Products · Orders
│           ├── admin/            # Users · Merchants
│           └── common/           # Login · Register
├── backend/                      # Spring Boot 后端工程
│   └── src/main/
│       ├── java/com/campus/takeout/
│       │   ├── common/           # Result · ResultCode · BusinessException · GlobalExceptionHandler
│       │   ├── config/           # Cors · MybatisPlus · OpenApi
│       │   ├── security/         # JwtUtil · AuthInterceptor · WebSecurityConfig
│       │   ├── controller/       # HealthController
│       │   ├── user/  shop/  category/  product/  cart/  order/  payment/  ai/  statistics/
│       │   ├── merchant/         # 商家主体、开店创建与菜单模板、店铺状态、菜品管理
│       │   ├── seed/             # 默认店铺种子数据
│       │   └── admin/            # 管理端接口（用户管理 / 商家审核 / 操作日志）
│       └── resources/
│           ├── application.yml           # 通用配置（不含真实密码）
│           └── application-local.yml.example  # 本机配置模板
├── docs/
│   ├── database.sql              # 建表 + 演示数据
│   ├── migrations/               # 增量 SQL（订单号、商家订单、AI 会话 meta、评分等）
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

> 若本机已有旧版本数据库，按 `docs/migrations/` 下的增量脚本顺序补执行即可。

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
- 用 `merchant1 / 123456` 登录 → 订单管理可接单 / 拒单 / 制作 / 完成，商家首页看板有图表
- 用 `admin / 123456` 登录 → 可查看用户列表、审核商家、切换商家营业状态
- 登录页「体验演示账号」展开后点击账号可快速填充用户名与密码；点击「项目演示入口」以学生身份进入演示模式，学生端顶部显示「演示模式」标识
- 学生端福小厨输入「20 元以内、不要辣、想吃米饭」→ 返回真实在售菜品推荐
- 学生端「已完成」订单可点「确认完成」并「评价」（按菜品逐项打分，每单一次），评价写入 `review` 表并参与 AI 推荐评分

## 演示账号

| 账号 | 密码 | 角色 |
|---|---|---|
| admin | 123456 | 平台管理员 |
| student1 | 123456 | 学生 |
| merchant1 | 123456 | 商家 |

密码在 `docs/database.sql` 中已写入 `123456` 对应的有效 BCrypt 哈希，导入后可直接登录。若自行改过库，请用 `POST /api/auth/register`（学生）或 `POST /api/auth/register/merchant`（商家入驻，需管理员审核）重新注册。登录页底部「体验演示账号」展开后可点击账号快速填入用户名与密码（仍需点击「登录」完成真实认证）；「项目演示入口」则不连接后端，以学生身份进入本地模拟数据演示。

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

最新开发成果集中在 `develop` 分支（三端页面、暖色 UI 改版、学生端 UI 2.0、登录注册页改版与演示入口、商家端菜品/订单/开店、AI 点餐升级为「福小厨」、首页美食分类归并、AI 会话与跨店推荐等），待通过 PR 合并回 `main`。

## 团队分工

| 成员 | 分支 | 负责范围 |
|---|---|---|
| A | feature/user-auth | 后端 common / config / security / user / shop，公共规范与集成 |
| B | feature/cart-order | 后端 category / product / cart / order / payment |
| C | feature/student-ui | 前端学生端页面 |
| D | feature/merchant-product · feature/merchant-order · feature/admin-console | 前端商家端 / 管理员端页面、ECharts 图表接入 |
| E | feature/ai-statistics | 后端 ai / statistics 模块 |

## 已知限制

- 演示模式仅覆盖学生端：登录页「项目演示入口」固定以学生身份进入，商家端/管理端演示需使用真实后端账号；演示模式不模拟库存扣减
- 订单确认与评价为基础版：确认完成后不改变订单状态（仍为 `COMPLETED`，仅记录 `confirm_time`）；评价每单一次、提交后不可修改或删除，暂不支持商家回复与图片评价；菜品评分已在店铺详情页展示（来自 `review` 表聚合）
- 商家端仅支持开店创建与营业状态切换，暂不支持编辑店铺基本资料（名称 / 简介 / 地址 / 配送费等）
- AI 接口仅做输入长度校验（`@Size`），暂未做调用频率限制
- 自动化测试目前覆盖 AI 模块（`backend/src/test` 下 7 个测试类），订单 / 支付 / 鉴权 / 购物车暂无自动化测试
- 前端主包体积约 1.2 MB（gzip 约 400 kB），尚未做路由级 `manualChunks` 拆分

## 常见问题

| 现象 | 原因与处理 |
|---|---|
| 业务接口长时间无响应、前端报 `timeout of 10000ms exceeded` | 数据库未连通。查看后端日志中的 `Access denied` / `HikariPool` 行，核对 `application-local.yml` 账号密码与库名 |
| 接口返回 HTTP 200 但 `code=500` | 异常被 `GlobalExceptionHandler` 包装，需看后端日志中的堆栈定位真实原因 |
| 修改 `application-local.yml` 后不生效 | 没有激活 profile。启动命令必须带 `SPRING_PROFILES_ACTIVE=local` |
| 前端 401 后不断跳登录页 | token 失效或后端未返回真实 HTTP 401，检查 `AuthInterceptor` 与 `request.js` |
| 前端 404 / 跨域 | 确认后端已在 8080 启动；前端统一走 Vite 代理 `/api` |
| 登录提示「用户名或密码错误」 | 数据库演示哈希被改动过，改用 `POST /api/auth/register` 注册新账号 |
