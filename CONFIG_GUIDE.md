# 抽奖系统配置说明文档

## MySQL数据库配置详解

### 基础连接配置
```yaml
datasource:
  url: jdbc:mysql://localhost:3306/lottery_demo?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
  username: root
  password: 123456
  driver-class-name: com.mysql.cj.jdbc.Driver
```

**URL参数说明：**
- `useUnicode=true&characterEncoding=utf8`: 支持中文字符
- `useSSL=false`: 关闭SSL连接（开发环境）
- `serverTimezone=Asia/Shanghai`: 设置时区为上海
- `allowPublicKeyRetrieval=true`: 允许客户端从服务器获取公钥

### HikariCP连接池配置
```yaml
hikari:
  maximum-pool-size: 20        # 最大连接池大小
  minimum-idle: 5              # 最小空闲连接数
  connection-timeout: 30000    # 连接超时时间(30秒)
  idle-timeout: 600000         # 空闲连接超时时间(10分钟)
  max-lifetime: 1800000        # 连接最大生存时间(30分钟)
  leak-detection-threshold: 60000  # 连接泄漏检测阈值(60秒)
```

### JPA/Hibernate配置
```yaml
jpa:
  hibernate:
    ddl-auto: validate          # 验证数据库表结构，不自动创建
  show-sql: false              # 不在控制台显示SQL
  properties:
    hibernate:
      dialect: org.hibernate.dialect.MySQL8Dialect
      format_sql: true         # 格式化SQL输出
      use_sql_comments: true   # 在SQL中添加注释
      jdbc:
        batch_size: 20         # 批处理大小
      order_inserts: true      # 对插入语句排序
      order_updates: true      # 对更新语句排序
```

## Redis配置详解

### 基础连接配置
```yaml
data:
  redis:
    host: localhost            # Redis服务器地址
    port: 6379                # Redis端口
    password:                 # Redis密码（空表示无密码）
    database: 0               # 使用的数据库编号
    timeout: 5000ms           # 命令执行超时时间
    connect-timeout: 10000ms  # 连接超时时间
```

### Lettuce连接池配置
```yaml
lettuce:
  pool:
    max-active: 20            # 最大活跃连接数
    max-idle: 10              # 最大空闲连接数
    min-idle: 5               # 最小空闲连接数
    max-wait: 2000ms          # 获取连接最大等待时间
  shutdown-timeout: 100ms     # 关闭超时时间
```

**为什么选择Lettuce？**
- 基于Netty的异步Redis客户端
- 支持连接池，性能更好
- 线程安全，支持并发访问

## RabbitMQ配置详解

### 基础连接配置
```yaml
rabbitmq:
  host: localhost             # RabbitMQ服务器地址
  port: 5672                  # RabbitMQ端口
  username: guest             # 用户名
  password: guest             # 密码
  virtual-host: /             # 虚拟主机
  connection-timeout: 15000   # 连接超时时间(15秒)
  requested-heartbeat: 60     # 心跳间隔(60秒)
```

### 发布者配置
```yaml
publisher-confirm-type: correlated  # 发布确认模式
publisher-returns: true             # 启用发布返回
template:
  mandatory: true                   # 强制路由
  receive-timeout: 5000            # 接收超时时间
  reply-timeout: 5000              # 回复超时时间
```

**发布确认模式说明：**
- `none`: 禁用发布确认
- `simple`: 同步等待确认
- `correlated`: 异步确认（推荐）

### 消费者配置
```yaml
listener:
  simple:
    acknowledge-mode: manual        # 手动确认模式
    concurrency: 5                  # 最小消费者数量
    max-concurrency: 10             # 最大消费者数量
    prefetch: 10                    # 预取消息数量
    default-requeue-rejected: false # 拒绝消息不重新入队
    retry:
      enabled: true                 # 启用重试
      max-attempts: 3               # 最大重试次数
      initial-interval: 1000        # 初始重试间隔(1秒)
      multiplier: 2                 # 重试间隔倍数
      max-interval: 10000           # 最大重试间隔(10秒)
```

**确认模式说明：**
- `auto`: 自动确认（消息一旦被消费者接收就确认）
- `manual`: 手动确认（需要在代码中手动确认）
- `none`: 不确认

## 抽奖系统业务配置详解

### Redis键前缀配置
```yaml
lottery:
  redis:
    stock-prefix: "lottery:stock:"        # 库存键前缀
    lock-prefix: "lottery:lock:"          # 分布式锁键前缀
    user-limit-prefix: "lottery:user:limit:"  # 用户限制键前缀
    lock-timeout: 10                      # 锁超时时间(秒)
```

### 抽奖策略配置
```yaml
strategy:
  default: "weighted_random"              # 默认策略类型
```

**可选策略类型：**
- `weighted_random`: 权重随机策略
- `fixed_probability`: 固定概率策略
- `differentiated`: 差异化策略
- `guaranteed`: 保底策略（未实现）

### 黑名单配置
```yaml
blacklist:
  user-ids: ""                           # 黑名单用户ID，逗号分隔
  ips: ""                                # 黑名单IP地址，逗号分隔
```

**使用示例：**
```yaml
blacklist:
  user-ids: "1001,1002,1003"
  ips: "192.168.1.100,10.0.0.1"
```

### 消息队列配置
```yaml
mq:
  exchange-name: "lottery.exchange"       # 主交换机名称
  prize-notify-queue: "lottery.prize.notify"     # 中奖通知队列
  reward-notify-queue: "lottery.reward.notify"   # 返利通知队列
  dead-letter-exchange: "lottery.dlx.exchange"   # 死信交换机
  dead-letter-queue: "lottery.dlx.queue"         # 死信队列
```

### 补偿任务配置
```yaml
compensation:
  max-retry: 3                           # 最大重试次数
  retry-interval: 300                    # 重试间隔(秒)
  scan-interval: 60                      # 扫描间隔(秒)
```

## 日志配置详解

```yaml
logging:
  level:
    com.example.lottery_demo: DEBUG      # 应用日志级别
    org.springframework.data.redis: DEBUG  # Redis操作日志
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n"
```

## 环境配置建议

### 开发环境
- MySQL: 本地安装或Docker容器
- Redis: 本地安装或Docker容器
- RabbitMQ: 本地安装或Docker容器

### 生产环境建议
```yaml
# 生产环境MySQL配置
datasource:
  hikari:
    maximum-pool-size: 50
    minimum-idle: 10
    leak-detection-threshold: 30000

# 生产环境Redis配置
data:
  redis:
    lettuce:
      pool:
        max-active: 50
        max-idle: 20
        min-idle: 10

# 生产环境RabbitMQ配置
rabbitmq:
  listener:
    simple:
      concurrency: 10
      max-concurrency: 20
      prefetch: 20
```

## Docker Compose快速启动

创建`docker-compose.yml`文件：

```yaml
version: '3.8'
services:
  mysql:
    image: mysql:8.0
    environment:
      MYSQL_ROOT_PASSWORD: 123456
      MYSQL_DATABASE: lottery_demo
    ports:
      - "3306:3306"
    volumes:
      - mysql_data:/var/lib/mysql

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"
    volumes:
      - redis_data:/data

  rabbitmq:
    image: rabbitmq:3-management
    environment:
      RABBITMQ_DEFAULT_USER: guest
      RABBITMQ_DEFAULT_PASS: guest
    ports:
      - "5672:5672"
      - "15672:15672"
    volumes:
      - rabbitmq_data:/var/lib/rabbitmq

volumes:
  mysql_data:
  redis_data:
  rabbitmq_data:
```

启动命令：
```bash
docker-compose up -d
```

## 配置验证

启动应用后，可以通过以下方式验证配置：

1. **数据库连接**: 查看启动日志中的HikariCP连接池信息
2. **Redis连接**: 查看Redis相关的DEBUG日志
3. **RabbitMQ连接**: 访问管理界面 http://localhost:15672
4. **抽奖功能**: 运行`LotterySystemTest`验证各组件集成

这套配置已经过优化，适合生产环境使用，同时保持了良好的可维护性和扩展性。