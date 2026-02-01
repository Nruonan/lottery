package com.example.lottery_demo.chain.handlers;

import com.example.lottery_demo.chain.LotteryCheckContext;
import com.example.lottery_demo.chain.LotteryCheckHandler;
import com.example.lottery_demo.dto.LotteryResponse;
import com.example.lottery_demo.service.RedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 分布式锁获取处理器
 * 获取用户级别的分布式锁，防止并发抽奖
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DistributedLockHandler extends LotteryCheckHandler {

    private final RedisService redisService;

    @Override
    protected LotteryResponse doCheck(LotteryCheckContext context) {
        String lockName = "lottery_user_" + context.getUserId() + "_" + context.getActivityId();

        log.debug("尝试获取分布式锁: lockName={}", lockName);

        String lockValue = redisService.acquireLock(lockName, 10);
        if (lockValue == null) {
            log.warn("获取分布式锁失败，请求过于频繁: userId={}, activityId={}",
                    context.getUserId(), context.getActivityId());
            return LotteryResponse.failure(429, "请求过于频繁，请稍后再试");
        }

        // 将锁信息保存到上下文中，供后续释放使用
        context.setLockName(lockName);
        context.setLockValue(lockValue);

        log.debug("获取分布式锁成功: lockName={}, lockValue={}", lockName, lockValue);
        return null;
    }

    @Override
    protected String getHandlerName() {
        return "分布式锁获取处理器";
    }
}