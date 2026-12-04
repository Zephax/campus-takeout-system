# Git 分支与协作规范

## 分支模型

```
main                 最终稳定版本，只放可交付代码（仅 A 合并）
  └── develop        团队日常集成分支（通过 PR/MR 合并）
       ├── feature/user-auth
       ├── feature/cart-order
       ├── feature/student-ui
       ├── feature/merchant-admin-ui
       └── feature/ai-statistics
```

- 禁止直接向 `main` / `develop` 推送。
- 每人在自己的 `feature/*` 分支开发，通过 PR/MR 合并到 `develop`，由 A 审核。

## 首次搭建（负责人 A 执行一次）

```bash
# 1. 本地建好项目骨架后初始化仓库
git init
git add .
git commit -m "chore: 初始化项目骨架与文档"

# 2. 主干命名为 main 并推送
git branch -M main
git remote add origin <仓库地址>
git push -u origin main

# 3. 从 main 创建 develop 并推送
git checkout -b develop
git push -u origin develop
```

然后在远程仓库把 `develop` 设为默认分支，并开启分支保护（见下）。

## 分支保护（禁止直推、仅 A 合并）

### GitHub
`Settings → Branches → Add branch protection rule`，对 `main`、`develop` 分别配置：

- 勾选 `Require a pull request before merging`，`Require approvals` 设为 1
- 勾选 `Restrict who can push to matching branches`，只保留 A
- 勾选 `Do not allow force pushes`、`Do not allow deletions`
- 若有 `Do not allow bypassing the above settings`，勾选

### Gitee
`仓库 → 管理 → 分支设置 / 保护分支 → 新建保护分支`：

- 保护 `main`、`develop`
- 「允许推送」只选 A；「允许合并」只选 A
- 开启「禁止强制推送」

> 注意：先推送 `main` 和 `develop`，再开启保护；否则可能连 A 自己都推不进去。

## 日常开发流程

```bash
# 开发前：同步 develop，切自己的功能分支
git checkout develop
git pull origin develop
git checkout -b feature/student-ui

# 提交并推送（只推 feature 分支）
git add .
git commit -m "feat: 完成学生端首页"
git push -u origin feature/student-ui
```

推送后在网页发起 PR/MR（目标 `develop`），A 审核后合并。合并后所有人及时 `git pull origin develop`。

## 提交信息规范

| 类型 | 用途 | 示例 |
|------|------|------|
| feat | 新增功能 | feat: 新增购物车商品数量修改 |
| fix | 修复缺陷 | fix: 修复订单金额计算错误 |
| docs | 文档修改 | docs: 更新数据库设计说明 |
| style | 格式调整 | style: 统一页面代码格式 |
| refactor | 重构 | refactor: 调整订单服务层结构 |
| test | 测试 | test: 增加模拟支付测试 |

## 禁止事项

- 提交 `node_modules`、`target`、`dist`、日志、IDE 缓存、真实密钥
- 使用 `git push --force` 覆盖共享分支
- 多人同时编辑公共文件（router/index.js、main.js、统一 Axios 封装、全局样式、database.sql）——公共文件指定唯一维护人
