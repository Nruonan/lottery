package com.example.lottery_demo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 行为返利通知消息DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RewardNotifyMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 消息ID（用于幂等性控制）
     */
    private String messageId;

    /**
     * 业务ID（抽奖记录ID或其他业务标识）
     */
    private String businessId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 活动ID
     */
    private Long activityId;

    /**
     * 返利类型：1-抽奖返利，2-分享返利，3-邀请返利
     */
    private Integer rewardType;

    /**
     * 返利金额
     */
    private BigDecimal rewardAmount;

    /**
     * 返利描述
     */
    private String rewardDesc;

    /**
     * 用户名
     */
    private String username;

    /**
     * 用户手机号
     */
    private String userPhone;

    /**
     * 行为发生时间
     */
    private LocalDateTime actionTime;

    /**
     * 消息创建时间
     */
    private LocalDateTime createTime;

    /**
     * 重试次数
     */
    private Integer retryCount = 0;

    /**
     * 备注信息
     */
    private String remark;
}