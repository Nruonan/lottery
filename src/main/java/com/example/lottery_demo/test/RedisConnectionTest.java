package com.example.lottery_demo.test;

import com.example.lottery_demo.service.RedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Redis连接测试
 */
@Slf4j
@Component
@Order(1) // 优先执行
@RequiredArgsConstructor
public class RedisConnectionTest implements CommandLineRunner {

    private final RedisService redisService;

    @Override
    public void run(String... args) throws Exception {
        try {
            log.info("开始Redis连接测试...");

            // 1. 基本连接测试
            redisService.set("test:connection", "success", 60, java.util.concurrent.TimeUnit.SECONDS);
            Object result = redisService.get("test:connection");
            log.info("Redis基本连接测试: {}", result);

            // 2. 简单分布式锁测试
            String lockValue = redisService.acquireLock("test_lock", 30);
            if (lockValue != null) {
                log.info("分布式锁获取成功: {}", lockValue);
                boolean released = redisService.releaseLock("test_lock", lockValue);
                log.info("分布式锁释放结果: {}", released);
            } else {
                log.warn("分布式锁获取失败");
            }

            // 3. 库存操作测试
            redisService.initStock(999L, 100);
            Integer stock = redisService.getStock(999L);
            log.info("初始化库存测试: productId=999, stock={}", stock);

            Long deductResult = redisService.deductStock(999L, 1, "test_business_001");
            log.info("库存扣减测试: result={}", deductResult);

            Integer newStock = redisService.getStock(999L);
            log.info("扣减后库存: {}", newStock);

            log.info("Redis连接测试完成");

        } catch (Exception e) {
            log.error("Redis连接测试失败", e);
        }
    }
}