package com.example.lottery_demo.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户抽奖记录实体类
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_user_lottery_record")
public class UserLotteryRecord extends BaseEntity {

    @TableField("user_id")
    private Long userId;

    @TableField("activity_id")
    private Long activityId;

    @TableField("product_id")
    private Long productId; // NULL表示未中奖

    @TableField("lottery_time")
    private LocalDateTime lotteryTime;

    @TableField("is_winner")
    private Integer isWinner = 0; // 1-中奖，0-未中奖

    @TableField("prize_status")
    private Integer prizeStatus = 0; // 0-待发放，1-已发放，2-发放失败

    @TableField("request_id")
    private String requestId; // 请求唯一标识，用于幂等性控制

    @TableField("client_ip")
    private String clientIp;

    @TableField("user_agent")
    private String userAgent;

    // 移除JPA关联，MyBatis-Plus中通过查询处理关联关系
}