package com.example.lottery_demo.strategy.impl;

import com.example.lottery_demo.entity.Product;
import com.example.lottery_demo.strategy.LotteryDrawStrategy;
import com.example.lottery_demo.strategy.LotteryStrategyType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Random;

/**
 * 权重随机抽奖策略
 * 基于产品的中奖概率权重进行随机抽奖
 */
@Slf4j
@Component
public class WeightedRandomStrategy implements LotteryDrawStrategy {

    private final Random random = new Random();

    @Override
    public Product executeDrawAlgorithm(List<Product> products, Long userId, Long activityId) {
        log.debug("执行权重随机抽奖策略: userId={}, activityId={}, productCount={}",
                userId, activityId, products.size());

        // 计算总权重
        BigDecimal totalProbability = products.stream()
                .map(Product::getWinProbability)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalProbability.compareTo(BigDecimal.ZERO) <= 0) {
            log.warn("所有产品的中奖概率都为0: userId={}, activityId={}", userId, activityId);
            return null;
        }

        // 生成随机数
        double randomValue = random.nextDouble();
        BigDecimal randomProbability = BigDecimal.valueOf(randomValue).multiply(totalProbability);

        log.debug("权重随机抽奖参数: totalProbability={}, randomValue={}, randomProbability={}",
                totalProbability, randomValue, randomProbability);

        // 根据权重选择产品
        BigDecimal currentProbability = BigDecimal.ZERO;
        for (Product product : products) {
            currentProbability = currentProbability.add(product.getWinProbability());
            if (randomProbability.compareTo(currentProbability) <= 0) {
                log.info("权重随机抽奖命中产品: userId={}, activityId={}, productId={}, productName={}, probability={}",
                        userId, activityId, product.getId(), product.getProductName(), product.getWinProbability());
                return product;
            }
        }

        log.info("权重随机抽奖未中奖: userId={}, activityId={}, randomValue={}, totalProbability={}",
                userId, activityId, randomValue, totalProbability);
        return null;
    }

    @Override
    public String getStrategyName() {
        return "权重随机抽奖策略";
    }

    @Override
    public LotteryStrategyType getStrategyType() {
        return LotteryStrategyType.WEIGHTED_RANDOM;
    }
}