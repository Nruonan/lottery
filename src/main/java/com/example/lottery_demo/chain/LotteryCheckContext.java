package com.example.lottery_demo.chain;

import com.example.lottery_demo.dto.LotteryRequest;
import com.example.lottery_demo.entity.LotteryActivity;
import com.example.lottery_demo.entity.Product;
import com.example.lottery_demo.entity.User;
import lombok.Data;

import java.util.List;

/**
 * 抽奖检查上下文
 * 包含抽奖过程中需要的所有数据
 */
@Data
public class LotteryCheckContext {

    /**
     * 抽奖请求
     */
    private LotteryRequest request;

    /**
     * 用户信息
     */
    private User user;

    /**
     * 活动信息
     */
    private LotteryActivity activity;

    /**
     * 可用奖品列表
     */
    private List<Product> availableProducts;

    /**
     * 用户已抽奖次数
     */
    private Long userDrawCount;

    /**
     * 是否在黑名单中
     */
    private Boolean inBlacklist;

    /**
     * 分布式锁值
     */
    private String lockValue;

    /**
     * 锁名称
     */
    private String lockName;

    /**
     * 构造函数
     * @param request 抽奖请求
     */
    public LotteryCheckContext(LotteryRequest request) {
        this.request = request;
    }

    /**
     * 获取用户ID
     * @return 用户ID
     */
    public Long getUserId() {
        return request.getUserId();
    }

    /**
     * 获取活动ID
     * @return 活动ID
     */
    public Long getActivityId() {
        return request.getActivityId();
    }

    /**
     * 获取请求ID
     * @return 请求ID
     */
    public String getRequestId() {
        return request.getRequestId();
    }

    /**
     * 检查是否有可用奖品
     * @return 是否有可用奖品
     */
    public boolean hasAvailableProducts() {
        return availableProducts != null && !availableProducts.isEmpty();
    }

    /**
     * 检查用户是否达到抽奖次数限制
     * @return 是否达到限制
     */
    public boolean isUserLimitReached() {
        if (activity == null || userDrawCount == null) {
            return false;
        }
        return userDrawCount >= activity.getMaxDrawCount();
    }
}