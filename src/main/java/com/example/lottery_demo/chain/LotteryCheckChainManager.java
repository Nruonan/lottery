package com.example.lottery_demo.chain;

import com.example.lottery_demo.chain.handlers.*;
import com.example.lottery_demo.dto.LotteryResponse;
import com.example.lottery_demo.service.RedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 抽奖检查责任链管理器
 * 负责构建和执行责任链
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LotteryCheckChainManager {

    private final ParameterValidationHandler parameterValidationHandler;
    private final UserActivityExistenceHandler userActivityExistenceHandler;
    private final BlacklistCheckHandler blacklistCheckHandler;
    private final DistributedLockHandler distributedLockHandler;
    private final UserLimitCheckHandler userLimitCheckHandler;
    private final StockCheckHandler stockCheckHandler;
    private final RedisService redisService;

    /**
     * 构建抽奖检查责任链
     * @return 责任链的头节点
     */
    public LotteryCheckHandler buildCheckChain() {
        // 构建责任链：参数校验 -> 用户活动存在性 -> 黑名单检查 -> 分布式锁 -> 用户限制检查 -> 库存检查
        parameterValidationHandler
                .setNext(userActivityExistenceHandler)
                .setNext(blacklistCheckHandler)
                .setNext(distributedLockHandler)
                .setNext(userLimitCheckHandler)
                .setNext(stockCheckHandler);

        return parameterValidationHandler;
    }

    /**
     * 执行抽奖检查责任链
     * @param context 抽奖上下文
     * @return 检查结果，null表示所有检查都通过
     */
    public LotteryResponse executeCheckChain(LotteryCheckContext context) {
        log.info("开始执行抽奖检查责任链: userId={}, activityId={}, requestId={}",
                context.getUserId(), context.getActivityId(), context.getRequestId());

        try {
            // 构建并执行责任链
            LotteryCheckHandler chainHead = buildCheckChain();
            LotteryResponse result = chainHead.handle(context);

            if (result != null) {
                log.warn("抽奖检查失败: userId={}, activityId={}, code={}, message={}",
                        context.getUserId(), context.getActivityId(), result.getCode(), result.getMessage());
                // 检查失败时释放锁
                releaseLockIfNeeded(context);
            } else {
                log.info("抽奖检查责任链执行完成，所有检查通过: userId={}, activityId={}",
                        context.getUserId(), context.getActivityId());
            }

            return result;
        } catch (Exception e) {
            log.error("抽奖检查责任链执行异常: userId={}, activityId={}",
                    context.getUserId(), context.getActivityId(), e);
            // 异常时释放锁
            releaseLockIfNeeded(context);
            return LotteryResponse.failure(500, "系统异常，请稍后重试");
        }
    }

    /**
     * 释放分布式锁（如果需要）
     * @param context 抽奖上下文
     */
    public void releaseLockIfNeeded(LotteryCheckContext context) {
        if (context.getLockName() != null && context.getLockValue() != null) {
            try {
                boolean released = redisService.releaseLock(context.getLockName(), context.getLockValue());
                log.debug("释放分布式锁: lockName={}, lockValue={}, success={}",
                        context.getLockName(), context.getLockValue(), released);
            } catch (Exception e) {
                log.error("释放分布式锁异常: lockName={}, lockValue={}",
                        context.getLockName(), context.getLockValue(), e);
            }
        }
    }
}