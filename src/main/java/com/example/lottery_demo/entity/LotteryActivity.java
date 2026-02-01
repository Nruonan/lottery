package com.example.lottery_demo.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 抽奖活动实体类
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_lottery_activity")
public class LotteryActivity extends BaseEntity {

    @TableField("activity_name")
    private String activityName;

    @TableField("activity_desc")
    private String activityDesc;

    @TableField("start_time")
    private LocalDateTime startTime;

    @TableField("end_time")
    private LocalDateTime endTime;

    @TableField("status")
    private Integer status = 1; // 1-进行中，2-已结束，0-已停用

    @TableField("max_draw_count")
    private Integer maxDrawCount = 1; // 每人最大抽奖次数

    @TableField("total_count")
    private Integer totalCount = 0; // 总抽奖次数
}