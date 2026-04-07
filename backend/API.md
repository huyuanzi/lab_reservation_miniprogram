# 实验室预约管理系统 API 文档

## 基础信息
- 基础URL: `http://localhost:8080`
- 响应格式: JSON
- 统一响应结构: `{ "code": 200, "msg": "success", "data": {} }`

---

## 一、认证模块 (/auth)

### 1. 获取验证码
```
GET /auth/captcha
```
**响应:**
```json
{
  "code": 200,
  "msg": "success",
  "data": {
    "captchaKey": "xxx",
    "captchaImage": "base64..."
  }
}
```

### 2. 用户注册
```
POST /auth/register
```
**请求体:**
```json
{
  "username": "xxx",
  "password": "xxx",
  "captchaKey": "xxx",
  "captchaCode": "xxx"
}
```

### 3. 用户登录
```
POST /auth/login
```
**请求体:**
```json
{
  "username": "xxx",
  "password": "xxx",
  "captchaKey": "xxx",
  "captchaCode": "xxx"
}
```

### 4. 用户登出
```
POST /auth/logout
```

### 5. 获取当前用户信息
```
GET /auth/profile
```

### 6. 修改密码
```
POST /auth/change-password
```
**请求体:**
```json
{
  "oldPassword": "xxx",
  "newPassword": "xxx"
}
```

---

## 二、实验室模块 (/lab)

### 1. 获取实验室列表
```
GET /lab/list
```

### 2. 获取实验室详情
```
GET /lab/detail/{id}
```

### 3. 获取实验室设备列表
```
GET /lab/{id}/devices
```

---

## 三、预约模块 (/reservation)

### 1. 创建预约
```
POST /reservation/create
```
**请求体:**
```json
{
  "labId": 1,
  "deviceId": 1,
  "startTime": "2024-01-01T09:00:00",
  "endTime": "2024-01-01T11:00:00"
}
```

### 2. 获取我的预约列表
```
GET /reservation/my
```

### 3. 取消预约
```
POST /reservation/cancel/{id}
```

### 4. 生成二维码
```
POST /reservation/qr-code/{id}
```

### 5. 扫码确认
```
POST /reservation/confirm
```
**请求体:**
```json
{
  "qrCode": "RESERVATION_1_xxx"
}
```

---

## 四、评价模块 (/feedback)

### 1. 提交评价
```
POST /feedback/submit
```
**请求体:**
```json
{
  "reservationId": 1,
  "labScore": 5,
  "deviceScore": 4,
  "content": "评价内容"
}
```

### 2. 获取实验室评价列表
```
GET /feedback/lab/{labId}
```

---

## 五、留言模块 (/message)

### 1. 提交留言
```
POST /message/submit
```
**请求体:**
```json
{
  "labId": 1,
  "deviceId": 1,
  "content": "留言内容"
}
```

### 2. 获取我的留言
```
GET /message/my
```

### 3. 获取实验室留言
```
GET /message/lab/{labId}
```

### 4. 删除留言
```
POST /message/delete/{id}
```

---

## 六、公告模块 (/announcement)

### 1. 获取公告列表
```
GET /announcement/list
```

### 2. 获取公告详情
```
GET /announcement/detail/{id}
```

---

## 七、管理员模块 (/admin)

### 用户管理

#### 1. 获取所有用户
```
GET /admin/user/list
```

#### 2. 禁用/启用用户
```
POST /admin/user/toggle/{userId}
```

#### 3. 设置用户角色
```
POST /admin/user/role/{userId}
```
**请求体:**
```json
{
  "role": 1
}
```

### 实验室管理

#### 4. 创建实验室
```
POST /admin/lab/create
```
**请求体:**
```json
{
  "name": "实验室名称",
  "location": "位置",
  "capacity": 30,
  "description": "描述"
}
```

#### 5. 更新实验室
```
POST /admin/lab/update/{id}
```

#### 6. 删除实验室
```
POST /admin/lab/delete/{id}
```

### 预约审核

#### 7. 获取所有预约
```
GET /admin/reservation/list
```

#### 8. 审核预约
```
POST /admin/reservation/audit/{id}
```
**请求体:**
```json
{
  "status": 1,
  "remark": "审核备注"
}
```

### 留言管理

#### 9. 获取所有留言
```
GET /admin/message/list
```

#### 10. 获取未回复留言
```
GET /admin/message/pending
```

#### 11. 回复留言
```
POST /admin/message/reply/{id}
```
**请求体:**
```json
{
  "reply": "回复内容"
}
```

---

## 八、公告管理 (/announcement/admin)

### 1. 创建公告
```
POST /announcement/admin/create
```
**请求体:**
```json
{
  "title": "公告标题",
  "content": "公告内容"
}
```

### 2. 更新公告
```
POST /announcement/admin/update/{id}
```

### 3. 删除公告
```
POST /announcement/admin/delete/{id}
```

### 4. 获取所有公告
```
GET /announcement/admin/all
```

---

## 九、数据统计 (/statistics)

### 1. 概览统计
```
GET /statistics/overview
```

### 2. 实验室使用统计
```
GET /statistics/lab-usage
```

### 3. 预约趋势
```
GET /statistics/reservation-trend
```

### 4. 设备使用率
```
GET /statistics/device-usage
```

---

## 十、智能化预约 (/smart) - 框架预留

### 1. 智能推荐
```
GET /smart/recommend?date=2024-01-01
```

### 2. 冲突检测
```
POST /smart/check-conflict
```
**请求体:**
```json
{
  "deviceId": 1,
  "startTime": "2024-01-01T09:00:00",
  "endTime": "2024-01-01T11:00:00"
}
```

### 3. 获取提醒
```
GET /smart/reminders
```

### 4. 获取审核规则
```
GET /smart/audit-rules
```

### 5. 更新审核规则
```
POST /smart/audit-rules
```

### 6. 智能审核
```
POST /smart/auto-audit/{reservationId}
```

---

## 状态码说明

| 状态码 | 说明 |
|--------|------|
| 200 | 成功 |
| 401 | 未登录 |
| 500 | 服务器错误 |

## 角色定义

| 角色值 | 说明 |
|--------|------|
| 0 | 普通用户 |
| 1 | 实验室管理员 |
| 2 | 超级管理员 |

## 预约状态

| 状态值 | 说明 |
|--------|------|
| 0 | 待审核 |
| 1 | 已通过 |
| 2 | 已拒绝 |
| 3 | 已取消 |
