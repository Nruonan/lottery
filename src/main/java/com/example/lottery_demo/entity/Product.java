package com.example.lottery_demo.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 产品实体类（奖品表）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_product")
public class Product extends BaseEntity {

    @TableField("activity_id")
    private Long activityId;

    @TableField("product_name")
    private String productName;

    @TableField("product_desc")
    private String productDesc;

    @TableField("product_image")
    private String productImage;

    @TableField("product_type")
    private Integer productType = 1; // 1-实物，2-虚拟物品，3-优惠券，4-积分

    @TableField("product_value")
    private BigDecimal productValue;

    @TableField("total_stock")
    private Integer totalStock = 0;

    @TableField("remaining_stock")
    private Integer remainingStock = 0;

    @TableField("win_probability")
    private BigDecimal winProbability = BigDecimal.ZERO; // 中奖概率（0-1之间）

    @TableField("sort_order")
    private Integer sortOrder = 0; // 排序权重

    @TableField("status")
    private Integer status = 1; // 1-正常，0-下架

    // 移除JPA关联，MyBatis-Plus中通过查询处理关联关系
}