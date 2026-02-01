package com.example.lottery_demo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 抽奖响应DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LotteryResponse {

    /**
     * 响应码：200-成功，400-参数错误，500-系统错误
     */
    private Integer code;

    /**
     * 响应消息
     */
    private String message;

    /**
     * 是否中奖
     */
    private Boolean isWinner;

    /**
     * 中奖产品信息
     */
    private PrizeInfo prizeInfo;

    /**
     * 抽奖记录ID
     */
    private Long recordId;

    /**
     * 抽奖时间
     */
    private LocalDateTime lotteryTime;

    /**
     * 剩余抽奖次数
     */
    private Integer remainingCount;

    /**
     * 中奖产品信息
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PrizeInfo {
        /**
         * 产品ID
         */
        private Long productId;

        /**
         * 产品名称
         */
        private String productName;

        /**
         * 产品描述
         */
        private String productDesc;

        /**
         * 产品图片
         */
        private String productImage;

        /**
         * 产品类型：1-实物，2-虚拟物品，3-优惠券，4-积分
         */
        private Integer productType;

        /**
         * 产品价值
         */
        private String productValue;
    }

    /**
     * 创建成功响应
     */
    public static LotteryResponse success(Boolean isWinner, PrizeInfo prizeInfo, Long recordId,
                                        LocalDateTime lotteryTime, Integer remainingCount) {
        LotteryResponse response = new LotteryResponse();
        response.setCode(200);
        response.setMessage(isWinner ? "恭喜中奖！" : "很遗憾，未中奖");
        response.setIsWinner(isWinner);
        response.setPrizeInfo(prizeInfo);
        response.setRecordId(recordId);
        response.setLotteryTime(lotteryTime);
        response.setRemainingCount(remainingCount);
        return response;
    }

    /**
     * 创建失败响应
     */
    public static LotteryResponse failure(Integer code, String message) {
        LotteryResponse response = new LotteryResponse();
        response.setCode(code);
        response.setMessage(message);
        response.setIsWinner(false);
        return response;
    }
}