package com.example.lottery_demo.chain.handlers;

import com.example.lottery_demo.chain.LotteryCheckContext;
import com.example.lottery_demo.chain.LotteryCheckHandler;
import com.example.lottery_demo.dto.LotteryResponse;
import com.example.lottery_demo.entity.LotteryActivity;
import com.example.lottery_demo.entity.User;
import com.example.lottery_demo.mapper.LotteryActivityMapper;
import com.example.lottery_demo.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 用户和活动存在性检查处理器
 * 检查用户和活动是否存在且有效
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserActivityExistenceHandler extends LotteryCheckHandler {

    private final UserMapper userMapper;
    private final LotteryActivityMapper activityMapper;

    @Override
    protected LotteryResponse doCheck(LotteryCheckContext context) {
        log.debug("执行用户和活动存在性检查: userId={}, activityId={}",
                context.getUserId(), context.getActivityId());

        // 检查用户是否存在
        User user = userMapper.selectById(context.getUserId());
        if (user == null) {
            log.warn("用户不存在: userId={}", context.getUserId());
            return LotteryResponse.failure(404, "用户不存在");
        }
        context.setUser(user);

        // 检查活动是否存在且有效
        LotteryActivity activity = activityMapper.findActiveActivityById(
                context.getActivityId(), LocalDateTime.now());
        if (activity == null) {
            log.warn("活动不存在或已失效: activityId={}", context.getActivityId());
            return LotteryResponse.failure(404, "活动不存在或已失效");
        }
        context.setActivity(activity);

        log.debug("用户和活动存在性检查通过: userId={}, activityId={}, username={}, activityName={}",
                context.getUserId(), context.getActivityId(), user.getUsername(), activity.getActivityName());
        return null;
    }

    @Override
    protected String getHandlerName() {
        return "用户活动存在性检查处理器";
    }
}