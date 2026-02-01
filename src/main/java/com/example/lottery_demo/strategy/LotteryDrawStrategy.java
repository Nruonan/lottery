package com.example.lottery_demo.strategy;

import com.example.lottery_demo.entity.Product;

import java.util.List;

/**
 * 抽奖算法策略接口
 * 定义不同的抽奖算法实现
 */
public interface LotteryDrawStrategy {

    /**
     * 执行抽奖算法
     * @param products 可用奖品列表
     * @param userId 用户ID（用于个性化算法）
     * @param activityId 活动ID（用于活动特定算法）
     * @return 中奖产品，null表示未中奖
     */
    Product executeDrawAlgorithm(List<Product> products, Long userId, Long activityId);

    /**
     * 获取策略名称
     * @return 策略名称
     */
    String getStrategyName();

    /**
     * 获取策略类型
     * @return 策略类型
     */
    LotteryStrategyType getStrategyType();
}