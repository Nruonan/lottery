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
 * 固定概率抽奖策略
 * 每个产品按照固定概率独立判断是否中奖
 */
@Slf4j
@Component
public class FixedProbabilityStrategy implements LotteryDrawStrategy {

    private final Random random = new Random();

    @Override
    public Product executeDrawAlgorithm(List<Product> products, Long userId, Long activityId) {
        log.debug("执行固定概率抽奖策略: userId={}, activityId={}, productCount={}",
                userId, activityId, products.size());

        // 按照产品顺序（通常按价值从高到低）逐个判断是否中奖
        for (Product product : products) {
            BigDecimal winProbability = product.getWinProbability();

            if (winProbability.compareTo(BigDecimal.ZERO) <= 0) {
                continue; // 跳过概率为0的产品
            }

            // 生成随机数判断是否中奖
            double randomValue = random.nextDouble();
            double probabilityValue = winProbability.doubleValue();

            log.debug("固定概率抽奖判断: productId={}, productName={}, probability={}, randomValue={}",
                    product.getId(), product.getProductName(), probabilityValue, randomValue);

            if (randomValue <= probabilityValue) {
                log.info("固定概率抽奖命中产品: userId={}, activityId={}, productId={}, productName={}, probability={}, randomValue={}",
                        userId, activityId, product.getId(), product.getProductName(), probabilityValue, randomValue);
                return product;
            }
        }

        log.info("固定概率抽奖未中奖: userId={}, activityId={}", userId, activityId);
        return null;
    }

    @Override
    public String getStrategyName() {
        return "固定概率抽奖策略";
    }

    @Override
    public LotteryStrategyType getStrategyType() {
        return LotteryStrategyType.FIXED_PROBABILITY;
    }
}