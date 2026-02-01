# 抽奖系统 (Lottery Demo)

一个基于Spring Boot的高并发抽奖系统，支持Redis库存管理、MQ消息补偿、分布式锁等企业级特性。

## 系统特性

### 🎯 核心功能
- **高并发抽奖**: 基于Redis + Lua脚本实现原子性库存扣减
- **概率控制**: 支持基于权重的概率抽奖算法
- **幂等性保证**: 防止重复抽奖，确保数据一致性
- **分布式锁**: 防止并发冲突，保证系统稳定性

### 🔧 技术架构
- **后端框架**: Spring Boot 3.5.10 + JPA + MySQL
- **缓存方案**: Redis + Lua脚本
- **消息队列**: RabbitMQ + 死信队列
- **补偿机制**: 定时任务 + 重试策略
- **数据库**: MySQL 8.0 + 分区表

### 📊 数据库设计
- **用户表**: 用户基础信息管理
- **活动表**: 抽奖活动配置管理
- **产品表**: 奖品信息和库存管理
- **抽奖记录表**: 用户抽奖历史记录（按时间分区）
- **补偿任务表**: MQ消息补偿任务管理
- **用户限制表**: 用户抽奖次数限制
- **库存日志表**: 库存变更审计日志
- **系统配置表**: 系统参数配置

## 快速开始

### 环境要求
- Java 17+
- MySQL 8.0+
- Redis 6.0+
- RabbitMQ 3.8+

### 安装步骤

1. **克隆项目**
```bash
git clone <repository-url>
cd lottery_demo
```

2. **配置数据库**
```sql
CREATE DATABASE lottery_demo CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

3. **执行数据库脚本**
```bash
# 执行建表脚本
mysql -u root -p lottery_demo < src/main/resources/db/migration/V1__create_lottery_tables.sql
```

4. **配置应用参数**
```yaml
# 修改 src/main/resources/application.yml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/lottery_demo
    username: your_username
    password: your_password
  data:
    redis:
      host: localhost
      port: 6379
  rabbitmq:
    host: localhost
    port: 5672
    username: guest
    password: guest
```

5. **启动应用**
```bash
./mvnw spring-boot:run
```

## API 接口

### 抽奖接口
```http
POST /api/lottery/draw
Content-Type: application/json

{
  "userId": 1,
  "activityId": 1,
  "requestId": "unique-request-id"
}
```

### 获取活动列表
```http
GET /api/lottery/activities
```

### 获取用户抽奖记录
```http
GET /api/lottery/records?userId=1&activityId=1
```

### 获取活动统计
```http
GET /api/lottery/activities/1/statistics
```

## 核心设计

### 1. 库存扣减方案
使用Redis + Lua脚本实现原子性库存操作：

```lua
-- 库存扣减脚本
local stockKey = KEYS[1]
local deductAmount = tonumber(ARGV[1])
local currentStock = tonumber(redis.call('GET', stockKey))

if currentStock < deductAmount then
    return 0  -- 库存不足
end

redis.call('SET', stockKey, currentStock - deductAmount)
return 1  -- 扣减成功
```

**优势**：
- 原子性操作，避免超卖
- 高性能，支持高并发
- 自动记录操作日志

### 2. 抽奖算法
基于权重的概率抽奖算法：

```java
// 计算总权重
BigDecimal totalProbability = products.stream()
    .map(Product::getWinProbability)
    .reduce(BigDecimal.ZERO, BigDecimal::add);

// 生成随机数并选择奖品
double randomValue = random.nextDouble();
BigDecimal randomProbability = BigDecimal.valueOf(randomValue).multiply(totalProbability);
```

**特点**：
- 支持灵活的概率配置
- 保证概率分布的准确性
- 支持动态调整中奖率

### 3. 消息补偿机制
基于RabbitMQ的可靠消息传递：

```java
// 发送消息 + 创建补偿任务
CompensationTask task = createCompensationTask(message);
compensationTaskService.createTask(task);
rabbitTemplate.convertAndSend(exchange, routingKey, message);
```

**补偿策略**：
- 定时扫描失败任务
- 指数退避重试策略
- 死信队列处理
- 人工介入机制

### 4. 并发控制
多层次的并发控制机制：

```java
// 分布式锁
String lockValue = redisService.acquireLock(lockName, 10);
try {
    // 用户限制检查
    Long result = redisService.checkUserLimit(userId, activityId, maxCount);
    // 执行抽奖逻辑
} finally {
    redisService.releaseLock(lockName, lockValue);
}
```

**保障措施**：
- Redis分布式锁防止并发冲突
- 用户抽奖次数限制
- 幂等性控制防重复
- 数据库事务保证一致性

## 性能优化

### 1. 数据库优化
- **分区表**: 抽奖记录按时间分区，提高查询性能
- **索引优化**: 针对高频查询建立复合索引
- **读写分离**: 支持主从分离架构

### 2. 缓存策略
- **Redis缓存**: 热点数据缓存，减少数据库压力
- **本地缓存**: 配置信息本地缓存
- **缓存预热**: 系统启动时预加载热点数据

### 3. 异步处理
- **MQ异步**: 中奖通知、返利处理异步化
- **线程池**: 合理配置线程池大小
- **批量处理**: 支持批量数据处理

## 监控告警

### 1. 业务监控
- 抽奖成功率监控
- 中奖率统计分析
- 库存预警机制
- 用户行为分析

### 2. 系统监控
- Redis连接池监控
- MQ队列积压监控
- 数据库连接监控
- 补偿任务执行监控

### 3. 告警机制
- 库存不足告警
- 消息积压告警
- 系统异常告警
- 性能指标告警

## 测试

### 单元测试
```bash
./mvnw test
```

### 压力测试
```bash
# 使用JMeter或其他压测工具
# 测试并发抽奖性能
```

### 功能测试
- 正常抽奖流程测试
- 并发抽奖测试
- 幂等性测试
- 异常场景测试

## 部署

### Docker部署
```dockerfile
FROM openjdk:17-jdk-slim
COPY target/lottery_demo-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

### K8s部署
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: lottery-demo
spec:
  replicas: 3
  selector:
    matchLabels:
      app: lottery-demo
  template:
    metadata:
      labels:
        app: lottery-demo
    spec:
      containers:
      - name: lottery-demo
        image: lottery-demo:latest
        ports:
        - containerPort: 8080
```

## 扩展功能

### 1. 多活动支持
- 支持同时运行多个抽奖活动
- 活动间资源隔离
- 灵活的活动配置

### 2. 营销玩法
- 分享抽奖
- 邀请返利
- 签到抽奖
- 任务抽奖

### 3. 数据分析
- 用户画像分析
- 抽奖行为分析
- 营销效果评估
- 实时数据大屏

## 常见问题

### Q: 如何防止超卖？
A: 使用Redis + Lua脚本实现原子性库存扣减，配合数据库库存校验，双重保障防止超卖。

### Q: 如何保证消息可靠性？
A: 采用补偿任务机制，消息发送失败时自动重试，配合死信队列处理异常消息。

### Q: 如何处理高并发？
A: 使用分布式锁、Redis缓存、异步处理等技术，支持高并发场景。

### Q: 如何调整中奖概率？
A: 修改产品表中的win_probability字段，系统会自动按新概率执行抽奖。

## 贡献指南

1. Fork 项目
2. 创建特性分支 (`git checkout -b feature/AmazingFeature`)
3. 提交更改 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 打开 Pull Request

## 许可证

本项目采用 MIT 许可证 - 查看 [LICENSE](LICENSE) 文件了解详情。

## 联系方式

- 项目维护者: Codex
- 邮箱: codex@example.com
- 项目地址: https://github.com/example/lottery_demo

---

**注意**: 这是一个演示项目，生产环境使用前请进行充分的测试和安全评估。