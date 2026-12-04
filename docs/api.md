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
| POST | /api/auth/login | 登录并返回令牌 |
| GET | /api/auth/info | 获取当前登录用户 |

### 店铺

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/shops | 店铺列表 |
| GET | /api/shops/{id} | 店铺详情 |

### 菜品

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/shops/{id}/products | 指定店铺菜品列表 |
| GET | /api/products/{id} | 菜品详情 |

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

### 商家

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/merchant/products | 商家菜品列表 |
| POST | /api/merchant/products | 新增菜品 |
| PUT | /api/merchant/products/{id} | 修改菜品 |
| PUT | /api/merchant/products/{id}/status | 菜品上下架 |
| GET | /api/merchant/orders | 商家订单列表 |
| POST | /api/merchant/orders/{id}/accept | 接单 |
| POST | /api/merchant/orders/{id}/reject | 拒单 |
| POST | /api/merchant/orders/{id}/prepare | 开始制作 |
| POST | /api/merchant/orders/{id}/complete | 完成订单 |

### AI

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/ai/recommend | 智能推荐 |
| POST | /api/ai/chat | 对话点餐 |
| POST | /api/ai/generate-description | 生成菜品介绍 |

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
