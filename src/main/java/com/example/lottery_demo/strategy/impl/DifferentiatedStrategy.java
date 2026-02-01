package com.example.lottery_demo.strategy.impl;

import com.example.lottery_demo.entity.Product;
import com.example.lottery_demo.entity.User;
import com.example.lottery_demo.mapper.UserMapper;
import com.example.lottery_demo.strategy.LotteryDrawStrategy;
import com.example.lottery_demo.strategy.LotteryStrategyType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Random;

/**
 * 差异化抽奖策略
 * 根据用户等级、VIP状态等因素调整中奖概率
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DifferentiatedStrategy implements LotteryDrawStrategy {

    private final Random random = new Random();
    private final UserMapper userMapper;

    @Override
    public Product executeDrawAlgorithm(List<Product> products, Long userId, Long activityId) {
        log.debug("执行差异化抽奖策略: userId={}, activityId={}, productCount={}",
                userId, activityId, products.size());

        // 获取用户信息
        User user = userMapper.selectById(userId);
        if (user == null) {
            log.warn("用户不存在，使用默认权重: userId={}", userId);
            return executeDefaultWeightedDraw(products, userId, activityId);
        }

        // 根据用户等级计算概率加成
        BigDecimal probabilityBonus = calculateProbabilityBonus(user);
        log.debug("用户概率加成: userId={}, userLevel={}, bonus={}",
                userId, user.getUserLevel(), probabilityBonus);

        // 计算调整后的总权重
        BigDecimal totalProbability = products.stream()
                .map(product -> product.getWinProbability().multiply(probabilityBonus))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalProbability.compareTo(BigDecimal.ZERO) <= 0) {
            log.warn("调整后所有产品的中奖概率都为0: userId={}, activityId={}", userId, activityId);
            return null;
        }

        // 生成随机数
        double randomValue = random.nextDouble();
        BigDecimal randomProbability = BigDecimal.valueOf(randomValue).multiply(totalProbability);

        log.debug("差异化抽奖参数: totalProbability={}, randomValue={}, randomProbability={}, bonus={}",
                totalProbability, randomValue, randomProbability, probabilityBonus);

        // 根据调整后的权重选择产品
        BigDecimal currentProbability = BigDecimal.ZERO;
        for (Product product : products) {
            BigDecimal adjustedProbability = product.getWinProbability().multiply(probabilityBonus);
            currentProbability = currentProbability.add(adjustedProbability);

            if (randomProbability.compareTo(currentProbability) <= 0) {
                log.info("差异化抽奖命中产品: userId={}, activityId={}, productId={}, productName={}, originalProbability={}, adjustedProbability={}, bonus={}",
                        userId, activityId, product.getId(), product.getProductName(),
                        product.getWinProbability(), adjustedProbability, probabilityBonus);
                return product;
            }
        }

        log.info("差异化抽奖未中奖: userId={}, activityId={}, randomValue={}, totalProbability={}, bonus={}",
                userId, activityId, randomValue, totalProbability, probabilityBonus);
        return null;
    }

    /**
     * 根据用户等级计算概率加成
     * @param user 用户信息
     * @return 概率加成倍数
     */
    private BigDecimal calculateProbabilityBonus(User user) {
        Integer userLevel = user.getUserLevel();
        if (userLevel == null) {
            return BigDecimal.ONE; // 默认无加成
        }

        // 根据用户等级给予不同的概率加成
        switch (userLevel) {
            case 1: // 普通用户
                return BigDecimal.valueOf(1.0);
            case 2: // 银牌用户
                return BigDecimal.valueOf(1.2);
            case 3: // 金牌用户
                return BigDecimal.valueOf(1.5);
            case 4: // 钻石用户
                return BigDecimal.valueOf(2.0);
            case 5: // VIP用户
                return BigDecimal.valueOf(3.0);
            default:
                return BigDecimal.ONE;
        }
    }

    /**
     * 执行默认权重抽奖（当用户信息不可用时）
     */
    private Product executeDefaultWeightedDraw(List<Product> products, Long userId, Long activityId) {
        BigDecimal totalProbability = products.stream()
                .map(Product::getWinProbability)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalProbability.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }

        double randomValue = random.nextDouble();
        BigDecimal randomProbability = BigDecimal.valueOf(randomValue).multiply(totalProbability);

        BigDecimal currentProbability = BigDecimal.ZERO;
        for (Product product : products) {
            currentProbability = currentProbability.add(product.getWinProbability());
            if (randomProbability.compareTo(currentProbability) <= 0) {
                return product;
            }
        }

        return null;
    }

    @Override
    public String getStrategyName() {
        return "差异化抽奖策略";
    }

    @Override
    public LotteryStrategyType getStrategyType() {
        return LotteryStrategyType.DIFFERENTIATED;
    }
}