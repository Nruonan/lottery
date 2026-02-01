package com.example.lottery_demo.strategy;

/**
 * 抽奖策略类型枚举
 */
public enum LotteryStrategyType {

    /**
     * 权重随机策略
     * 基于产品权重进行随机抽奖
     */
    WEIGHTED_RANDOM("weighted_random", "权重随机策略"),

    /**
     * 固定概率策略
     * 基于固定概率进行抽奖
     */
    FIXED_PROBABILITY("fixed_probability", "固定概率策略"),

    /**
     * 差异化策略
     * 根据用户等级或其他因素进行差异化抽奖
     */
    DIFFERENTIATED("differentiated", "差异化策略"),

    /**
     * 保底策略
     * 保证用户在一定次数内必中奖
     */
    GUARANTEED("guaranteed", "保底策略");

    private final String code;
    private final String description;

    LotteryStrategyType(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    /**
     * 根据代码获取策略类型
     * @param code 策略代码
     * @return 策略类型
     */
    public static LotteryStrategyType fromCode(String code) {
        for (LotteryStrategyType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return WEIGHTED_RANDOM; // 默认策略
    }
}