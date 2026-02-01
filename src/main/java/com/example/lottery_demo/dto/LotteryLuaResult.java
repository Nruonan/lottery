package com.example.lottery_demo.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 统一抽奖Lua脚本执行结果
 * 用于解析lua脚本返回的JSON结果
 */
@Data
public class LotteryLuaResult {

    /**
     * 执行结果代码
     * 1-成功，0-失败，-1-异常
     */
    private Integer code;

    /**
     * 结果消息
     */
    private String message;

    /**
     * 详细数据
     */
    private LotteryLuaData data;

    /**
     * 检查是否执行成功
     * @return 是否成功
     */
    public boolean isSuccess() {
        return code != null && code == 1;
    }

    /**
     * 检查是否执行失败
     * @return 是否失败
     */
    public boolean isFailed() {
        return code != null && code == 0;
    }

    /**
     * 检查是否执行异常
     * @return 是否异常
     */
    public boolean isError() {
        return code != null && code == -1;
    }

    /**
     * Lua脚本执行详细数据
     */
    @Data
    public static class LotteryLuaData {

        /**
         * 用户限制检查结果
         * 1-可以抽奖，0-超过限制
         */
        @JsonProperty("userLimitResult")
        private Integer userLimitResult;

        /**
         * 库存操作结果
         * 1-操作成功，0-库存不足，-1-产品不存在
         */
        @JsonProperty("stockResult")
        private Integer stockResult;

        /**
         * 锁释放结果
         */
        @JsonProperty("lockReleased")
        private Boolean lockReleased;

        /**
         * 用户当前抽奖次数
         */
        @JsonProperty("userDrawCount")
        private Integer userDrawCount;

        /**
         * 检查用户限制是否通过
         * @return 是否通过
         */
        public boolean isUserLimitPassed() {
            return userLimitResult != null && userLimitResult == 1;
        }

        /**
         * 检查库存操作是否成功
         * @return 是否成功
         */
        public boolean isStockOperationSuccess() {
            return stockResult != null && stockResult == 1;
        }

        /**
         * 检查是否库存不足
         * @return 是否库存不足
         */
        public boolean isStockInsufficient() {
            return stockResult != null && stockResult == 0;
        }

        /**
         * 检查是否产品不存在
         * @return 是否产品不存在
         */
        public boolean isProductNotExists() {
            return stockResult != null && stockResult == -1;
        }

        /**
         * 检查锁是否成功释放
         * @return 是否成功释放
         */
        public boolean isLockReleased() {
            return lockReleased != null && lockReleased;
        }
    }
}