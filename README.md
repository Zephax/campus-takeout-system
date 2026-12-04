# P10 校园外卖点餐系统

校园学生与周边商家的线上点餐平台，覆盖「浏览店铺 → 购物车 → 下单 → 模拟支付 → 商家处理订单」主流程，并提供 AI 推荐、AI 对话点餐、AI 菜品文案与经营数据看板等特色功能。

- 技术栈：Vue 3 + Vite + Element Plus（前端） / Spring Boot + MyBatis-Plus（后端） / MySQL 8
- 架构：前后端分离、模块化单体
- 团队：5 人 · 4 周 · 32 课时

## 目录结构

```
campus-takeout-system/
├── frontend/            # Vue 3 前端工程
│   └── src/
│       ├── api/         # 按模块拆分的 API 封装
│       ├── assets/
│       ├── components/  # 公共组件
│       ├── layouts/
│       ├── router/
│       ├── stores/      # Pinia
│       ├── utils/       # Axios、鉴权工具
│       └── views/       # student / merchant / admin / common
├── backend/             # Spring Boot 后端工程
│   └── src/main/java/com/campus/takeout/
│       ├── common/      # 统一响应、异常、工具
│       ├── config/      # 配置类
│       ├── security/    # JWT 鉴权
│       ├── controller/  # 通用控制器（健康检查等）
│       └── user/ merchant/ shop/ category/ product/ cart/ order/ payment/ statistics/ ai/
├── docs/
│   ├── database.sql     # 建表与演示数据
│   ├── api.md           # 接口规范
│   └── git-workflow.md  # 分支与协作规范
├── .gitignore
└── README.md
```

## 本地启动

### 1. 数据库（MySQL 8）

```bash
# 创建库与表（脚本内含 CREATE DATABASE）
mysql -uroot -p < docs/database.sql
```

### 2. 后端（Spring Boot，默认端口 8080，统一前缀 /api）

```bash
cd backend
# 可选：复制配置模板并修改本地数据库账号密码
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
mvn clean package -DskipTests
mvn spring-boot:run
```

- 健康检查：`GET http://localhost:8080/api/health`
- 接口文档（Knife4j）：`http://localhost:8080/api/doc.html`

### 3. 前端（Vue 3，默认端口 5173）

```bash
cd frontend
npm install
npm run dev
# 打开 http://localhost:5173
```

前端通过 Vite 代理把 `/api` 转发到后端 `http://localhost:8080`。

## 演示账号（见 docs/database.sql 演示数据）

| 账号 | 密码 | 角色 |
|------|------|------|
| admin | 123456 | 平台管理员 |
| student1 | 123456 | 学生 |
| merchant1 | 123456 | 商家 |

> 若登录失败，请调用 `POST /api/auth/register` 重新注册账号（密码由后端 BCrypt 加密）。

## 分支与协作

详见 [docs/git-workflow.md](docs/git-workflow.md)。

- `main`：仅存放可交付版本，仅负责人 A 合并
- `develop`：日常集成分支，通过 PR/MR 合并
- `feature/*`：成员各自的功能分支

## 团队成员与模块分工

| 成员 | 分支 | 负责范围 |
|------|------|----------|
| A | feature/user-auth | 后端 common/config/security/user/merchant，公共规范与集成 |
| B | feature/cart-order | 后端 cart/order/payment |
| C | feature/student-ui | 前端学生端页面 |
| D | feature/merchant-admin-ui | 前端商家端 / 管理员端页面 |
| E | feature/ai-statistics | 后端 ai/statistics 与图表组件 |

## 统一约定

- 接口统一前缀 `/api`，统一响应 `{ code, message, data }`
- 金额使用 `DECIMAL(10,2)`，由后端计算，不信任前端传入总金额
- 权限必须由后端校验，前端路由守卫仅改善交互
- AI 密钥只放在后端环境变量 / 本地配置，禁止提交到 Git
