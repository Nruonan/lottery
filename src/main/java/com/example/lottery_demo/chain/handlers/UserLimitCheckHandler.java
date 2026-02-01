package com.example.lottery_demo.chain.handlers;

import com.example.lottery_demo.chain.LotteryCheckContext;
import com.example.lottery_demo.chain.LotteryCheckHandler;
import com.example.lottery_demo.dto.LotteryResponse;
import com.example.lottery_demo.mapper.UserLotteryRecordMapper;
import com.example.lottery_demo.service.RedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 用户抽奖次数限制检查处理器
 * 检查用户是否达到最大抽奖次数限制
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserLimitCheckHandler extends LotteryCheckHandler {

    private final RedisService redisService;
    private final UserLotteryRecordMapper recordMapper;

    @Override
    protected LotteryResponse doCheck(LotteryCheckContext context) {
        log.debug("执行用户抽奖次数限制检查: userId={}, activityId={}, maxDrawCount={}",
                context.getUserId(), context.getActivityId(), context.getActivity().getMaxDrawCount());

        // 使用Redis检查用户抽奖次数限制
        Long userLimitResult = redisService.checkUserLimit(
                context.getUserId(),
                context.getActivityId(),
                context.getActivity().getMaxDrawCount()
        );

        if (userLimitResult == 0L) {
            log.warn("用户已达到最大抽奖次数限制: userId={}, activityId={}, maxDrawCount={}",
                    context.getUserId(), context.getActivityId(), context.getActivity().getMaxDrawCount());
            return LotteryResponse.failure(403, "已达到最大抽奖次数限制");
        }

        // 获取用户已抽奖次数（用于后续统计）
        long userDrawCount = recordMapper.countByUserIdAndActivityId(
                context.getUserId(), context.getActivityId());
        context.setUserDrawCount(userDrawCount);

        log.debug("用户抽奖次数限制检查通过: userId={}, activityId={}, currentCount={}, maxCount={}",
                context.getUserId(), context.getActivityId(), userDrawCount, context.getActivity().getMaxDrawCount());
        return null;
    }

    @Override
    protected String getHandlerName() {
        return "用户抽奖次数限制检查处理器";
    }
}