# 登录失败限制时序图

[返回接口契约](login.md)

## 第三次失败至锁定到期

假设账号 admin 已连续两次输错密码。时间从第三次失败开始计算。图中两个服务实例在同一 JVM 内运行，使用同一份失败记录。

```mermaid
sequenceDiagram
    participant U as 调用方
    participant A as LoginService 实例 A
    participant B as LoginService 实例 B
    participant M as 共享失败记录
    U->>A: 第 0 秒，提交错误密码
    A->>M: 读取 admin 的记录
    M-->>A: 已连续失败 2 次
    A->>M: 次数增加到 3，锁定至第 300 秒
    A-->>U: null
    U->>B: 第 299 秒，提交正确密码
    B->>M: 查询锁定截止时间
    M-->>B: 第 300 秒
    Note over B,M: 锁定尚未到期，保留截止时间
    B-->>U: null
    U->>B: 第 300 秒，再次尝试登录
    B->>M: 读取并移除已到期的记录
    alt 密码正确
        B->>M: 清除该账号的失败记录
        B-->>U: 返回 Token
    else 非空密码错误
        B->>M: 从第 1 次失败重新计数
        B-->>U: null
    end
```

## 边界说明

服务先过滤无效账号与空密码，再进入同步块。遇到锁定记录时，只有当前时刻严格早于截止时刻才直接拒绝。到期后首次有效请求触发清理，无需后台定时任务。

TC-006 在第 300 秒先提交错误密码，再提交正确密码。前一次返回 null，后一次取得令牌，说明旧锁定已经解除。
