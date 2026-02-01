package com.example.lottery_demo.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 补偿任务实体类
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_compensation_task")
public class CompensationTask extends BaseEntity {

    @TableField("task_type")
    private String taskType; // PRIZE_NOTIFY-中奖通知，REWARD_NOTIFY-行为返利

    @TableField("business_id")
    private String businessId; // 业务ID（如抽奖记录ID）

    @TableField("task_data")
    private String taskData; // 任务数据（JSON格式）

    @TableField("status")
    private Integer status = 0; // 0-待处理，1-处理中，2-成功，3-失败

    @TableField("retry_count")
    private Integer retryCount = 0; // 重试次数

    @TableField("max_retry_count")
    private Integer maxRetryCount = 3; // 最大重试次数

    @TableField("next_retry_time")
    private LocalDateTime nextRetryTime; // 下次重试时间

    @TableField("error_message")
    private String errorMessage; // 错误信息

    @TableField("complete_time")
    private LocalDateTime completeTime; // 完成时间
}