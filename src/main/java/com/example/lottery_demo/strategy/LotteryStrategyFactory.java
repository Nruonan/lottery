package com.example.lottery_demo.strategy;

import com.example.lottery_demo.strategy.impl.DifferentiatedStrategy;
import com.example.lottery_demo.strategy.impl.FixedProbabilityStrategy;
import com.example.lottery_demo.strategy.impl.WeightedRandomStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 抽奖策略工厂
 * 负责创建和管理不同的抽奖策略实例
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LotteryStrategyFactory {

    private final WeightedRandomStrategy weightedRandomStrategy;
    private final FixedProbabilityStrategy fixedProbabilityStrategy;
    private final DifferentiatedStrategy differentiatedStrategy;

    /**
     * 默认抽奖策略类型
     */
    @Value("${lottery.strategy.default:weighted_random}")
    private String defaultStrategyType;

    /**
     * 策略实例缓存
     */
    private Map<LotteryStrategyType, LotteryDrawStrategy> strategyCache;

    /**
     * 初始化策略缓存
     */
    private void initStrategyCache() {
        if (strategyCache == null) {
            strategyCache = new HashMap<>();
            strategyCache.put(LotteryStrategyType.WEIGHTED_RANDOM, weightedRandomStrategy);
            strategyCache.put(LotteryStrategyType.FIXED_PROBABILITY, fixedProbabilityStrategy);
            strategyCache.put(LotteryStrategyType.DIFFERENTIATED, differentiatedStrategy);
        }
    }

    /**
     * 根据策略类型获取策略实例
     * @param strategyType 策略类型
     * @return 策略实例
     */
    public LotteryDrawStrategy getStrategy(LotteryStrategyType strategyType) {
        initStrategyCache();

        LotteryDrawStrategy strategy = strategyCache.get(strategyType);
        if (strategy == null) {
            log.warn("未找到指定的抽奖策略，使用默认策略: requestedType={}, defaultType={}",
                    strategyType, getDefaultStrategyType());
            strategy = getDefaultStrategy();
        }

        log.debug("获取抽奖策略: strategyType={}, strategyName={}",
                strategyType, strategy.getStrategyName());
        return strategy;
    }

    /**
     * 根据策略代码获取策略实例
     * @param strategyCode 策略代码
     * @return 策略实例
     */
    public LotteryDrawStrategy getStrategy(String strategyCode) {
        LotteryStrategyType strategyType = LotteryStrategyType.fromCode(strategyCode);
        return getStrategy(strategyType);
    }

    /**
     * 获取默认策略实例
     * @return 默认策略实例
     */
    public LotteryDrawStrategy getDefaultStrategy() {
        LotteryStrategyType defaultType = getDefaultStrategyType();
        return getStrategy(defaultType);
    }

    /**
     * 获取默认策略类型
     * @return 默认策略类型
     */
    public LotteryStrategyType getDefaultStrategyType() {
        return LotteryStrategyType.fromCode(defaultStrategyType);
    }

    /**
     * 根据活动ID获取策略实例（可扩展为从数据库读取活动配置）
     * @param activityId 活动ID
     * @return 策略实例
     */
    public LotteryDrawStrategy getStrategyByActivity(Long activityId) {
        // TODO: 可以从数据库中读取活动配置的策略类型
        // 目前使用默认策略
        log.debug("根据活动获取抽奖策略: activityId={}, 使用默认策略", activityId);
        return getDefaultStrategy();
    }

    /**
     * 根据用户等级获取推荐策略
     * @param userLevel 用户等级
     * @return 策略实例
     */
    public LotteryDrawStrategy getStrategyByUserLevel(Integer userLevel) {
        if (userLevel != null && userLevel >= 3) {
            // 高等级用户使用差异化策略
            log.debug("高等级用户使用差异化策略: userLevel={}", userLevel);
            return getStrategy(LotteryStrategyType.DIFFERENTIATED);
        } else {
            // 普通用户使用默认策略
            log.debug("普通用户使用默认策略: userLevel={}", userLevel);
            return getDefaultStrategy();
        }
    }

    /**
     * 获取所有可用的策略类型
     * @return 策略类型数组
     */
    public LotteryStrategyType[] getAllStrategyTypes() {
        return LotteryStrategyType.values();
    }
}