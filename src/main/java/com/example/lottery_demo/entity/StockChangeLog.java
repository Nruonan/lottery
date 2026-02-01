package com.example.lottery_demo.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 库存变更日志实体类
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_stock_change_log")
public class StockChangeLog extends BaseEntity {

    /**
     * 产品ID
     */
    private Long productId;

    /**
     * 变更类型：1-扣减，2-回滚，3-补充，4-同步
     */
    private Integer changeType;

    /**
     * 变更数量
     */
    private Integer changeAmount;

    /**
     * 变更前库存
     */
    private Integer beforeStock;

    /**
     * 变更后库存
     */
    private Integer afterStock;

    /**
     * 业务ID（如抽奖记录ID）
     */
    private String businessId;

    /**
     * 操作者
     */
    private String operator;

    /**
     * 备注
     */
    private String remark;

    // 注意：createTime和updateTime已经在BaseEntity中定义了
}