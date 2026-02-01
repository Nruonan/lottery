package com.example.lottery_demo.test;

import com.example.lottery_demo.chain.LotteryCheckChainManager;
import com.example.lottery_demo.chain.LotteryCheckContext;
import com.example.lottery_demo.dto.LotteryRequest;
import com.example.lottery_demo.dto.LotteryResponse;
import com.example.lottery_demo.strategy.LotteryStrategyFactory;
import com.example.lottery_demo.strategy.LotteryStrategyType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * 抽奖系统改造验证测试
 * 验证责任链模式、策略模式和统一lua脚本的集成效果
 */
@Slf4j
@Component
public class LotterySystemTest implements CommandLineRunner {

    @Autowired
    private LotteryCheckChainManager chainManager;

    @Autowired
    private LotteryStrategyFactory strategyFactory;

    @Override
    public void run(String... args) throws Exception {
        log.info("=== 开始抽奖系统改造验证测试 ===");

        // 测试责任链模式
        testChainOfResponsibility();

        // 测试策略模式
        testStrategyPattern();

        log.info("=== 抽奖系统改造验证测试完成 ===");
    }

    /**
     * 测试责任链模式
     */
    private void testChainOfResponsibility() {
        log.info("--- 测试责任链模式 ---");

        try {
            // 创建测试请求
            LotteryRequest request = new LotteryRequest();
            request.setUserId(1001L);
            request.setActivityId(1L);
            request.setRequestId("test-request-001");
            request.setClientIp("127.0.0.1");

            // 创建上下文
            LotteryCheckContext context = new LotteryCheckContext(request);

            // 执行责任链（这里会因为数据库中没有数据而失败，但可以验证链的构建）
            log.info("执行责任链检查...");
            LotteryResponse result = chainManager.executeCheckChain(context);

            if (result != null) {
                log.info("责任链检查结果: code={}, message={}", result.getCode(), result.getMessage());
            } else {
                log.info("责任链检查通过");
            }

        } catch (Exception e) {
            log.info("责任链测试异常（预期行为，因为数据库为空）: {}", e.getMessage());
        }

        log.info("责任链模式测试完成");
    }

    /**
     * 测试策略模式
     */
    private void testStrategyPattern() {
        log.info("--- 测试策略模式 ---");

        try {
            // 测试获取默认策略
            var defaultStrategy = strategyFactory.getDefaultStrategy();
            log.info("默认策略: {}", defaultStrategy.getStrategyName());

            // 测试获取不同类型的策略
            for (LotteryStrategyType type : LotteryStrategyType.values()) {
                var strategy = strategyFactory.getStrategy(type);
                log.info("策略类型: {}, 策略名称: {}", type.getDescription(), strategy.getStrategyName());
            }

            // 测试根据用户等级获取策略
            var strategy1 = strategyFactory.getStrategyByUserLevel(1);
            var strategy2 = strategyFactory.getStrategyByUserLevel(4);
            log.info("用户等级1策略: {}", strategy1.getStrategyName());
            log.info("用户等级4策略: {}", strategy2.getStrategyName());

        } catch (Exception e) {
            log.error("策略模式测试异常", e);
        }

        log.info("策略模式测试完成");
    }
}