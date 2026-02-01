package com.example.lottery_demo.chain.handlers;

import com.example.lottery_demo.chain.LotteryCheckContext;
import com.example.lottery_demo.chain.LotteryCheckHandler;
import com.example.lottery_demo.dto.LotteryResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 参数校验处理器
 * 检查抽奖请求的基本参数是否有效
 */
@Slf4j
@Component
public class ParameterValidationHandler extends LotteryCheckHandler {

    @Override
    protected LotteryResponse doCheck(LotteryCheckContext context) {
        log.debug("执行参数校验检查: userId={}, activityId={}",
                context.getUserId(), context.getActivityId());

        // 检查用户ID
        if (context.getUserId() == null) {
            log.warn("参数校验失败: 用户ID不能为空");
            return LotteryResponse.failure(400, "用户ID不能为空");
        }

        // 检查活动ID
        if (context.getActivityId() == null) {
            log.warn("参数校验失败: 活动ID不能为空");
            return LotteryResponse.failure(400, "活动ID不能为空");
        }

        // 检查请求ID
        if (context.getRequestId() == null || context.getRequestId().trim().isEmpty()) {
            log.warn("参数校验失败: 请求ID不能为空");
            return LotteryResponse.failure(400, "请求ID不能为空");
        }

        log.debug("参数校验通过: userId={}, activityId={}",
                context.getUserId(), context.getActivityId());
        return null;
    }

    @Override
    protected String getHandlerName() {
        return "参数校验处理器";
    }
}