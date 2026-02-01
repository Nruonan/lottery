package com.example.lottery_demo.dto;

import lombok.Data;

import jakarta.validation.constraints.NotNull;

/**
 * 抽奖请求DTO
 */
@Data
public class LotteryRequest {

    /**
     * 用户ID
     */
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    /**
     * 活动ID
     */
    @NotNull(message = "活动ID不能为空")
    private Long activityId;

    /**
     * 请求ID（用于幂等性控制）
     */
    private String requestId;

    /**
     * 客户端IP
     */
    private String clientIp;

    /**
     * 用户代理
     */
    private String userAgent;
}