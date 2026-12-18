# 新人接入清单

目标：新成员在 10 分钟内把项目跑起来，能独立拉取代码、启动前后端并提交第一个 PR。

## 1. 前置条件

- 已安装 Git、JDK 17、Maven 3.9+、Node.js 18+、MySQL 8
- 已收到 GitHub 协作者邀请，并能登录 GitHub
- 拿到仓库地址与本地数据库账号

## 2. 接入步骤

| 步骤 | 操作 / 命令 |
|------|-------------|
| 1 接受邀请 | 打开邮件点 Accept，或在仓库 Settings → Collaborators 确认已在列表 |
| 2 配置身份 | `git config --global user.name "你的名字"`<br>`git config --global user.email "你的邮箱"` |
| 3 克隆仓库 | `git clone https://github.com/Zephax/campus-takeout-system.git` |
| 4 切到 develop | `cd campus-takeout-system`<br>`git checkout develop` |
| 5 准备本地配置 | `cp backend/src/main/resources/application-local.yml.example backend/src/main/resources/application-local.yml`<br>然后按本机数据库修改账号密码 |
| 6 初始化数据库 | 新建库：`mysql -uroot -p < docs/database.sql`（已含最新表结构）；<br>已建旧库升级：按顺序执行 `docs/migrations/` 下的脚本（各脚本仅执行一次） |
| 7 启动后端 | `cd backend`<br>`mvn spring-boot:run`<br>访问 `http://localhost:8080/api/health` 应返回 `status=UP` |
| 8 启动前端 | `cd frontend`<br>`npm install`<br>`npm run dev`<br>打开 `http://localhost:5173` |

## 3. 接入验证清单

- `git branch` 显示当前在 develop，且 `git pull` 无报错
- 后端 `/api/health` 返回 `code=200`
- 前端登录页可打开，可点「演示进入」看到各端页面
- 数据库 `campus_takeout` 已建库并有演示数据

## 4. 常见问题

| 现象 | 处理 |
|------|------|
| push 被拒绝（protected branch） | 正常，禁止直推 main/develop；请推 feature 分支并走 PR |
| 后端启动报数据库连接失败 | 检查 MySQL 是否启动、`application-local.yml` 用户名密码与库名是否正确 |
| 前端 404 / 跨域 | 确认后端已启动在 8080；前端通过 Vite 代理 `/api` 转发 |
| 登录接口未实现 | 骨架阶段可用「演示进入」；登录联调由 A 在 user 模块实现 |

## 5. 第一个 PR

```bash
git checkout develop
git pull origin develop
git checkout -b feature/你的模块
# 开发并提交
git add .
git commit -m "feat: ..."
git push -u origin feature/你的模块
```

推到 GitHub 后发起 PR（base = `develop`），套用 PR 模板，等待 A 审核合并。
