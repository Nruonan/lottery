package com.example.lottery_demo.chain.handlers;

import com.example.lottery_demo.chain.LotteryCheckContext;
import com.example.lottery_demo.chain.LotteryCheckHandler;
import com.example.lottery_demo.dto.LotteryResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 黑名单检查处理器
 * 检查用户是否在黑名单中
 */
@Slf4j
@Component
public class BlacklistCheckHandler extends LotteryCheckHandler {

    /**
     * 黑名单用户ID列表，从配置文件读取
     */
    @Value("${lottery.blacklist.user-ids:}")
    private String blacklistUserIds;

    /**
     * 黑名单IP列表，从配置文件读取
     */
    @Value("${lottery.blacklist.ips:}")
    private String blacklistIps;

    @Override
    protected LotteryResponse doCheck(LotteryCheckContext context) {
        log.debug("执行黑名单检查: userId={}, clientIp={}",
                context.getUserId(), context.getRequest().getClientIp());

        // 检查用户ID黑名单
        if (isUserInBlacklist(context.getUserId())) {
            log.warn("用户在黑名单中: userId={}", context.getUserId());
            context.setInBlacklist(true);
            return LotteryResponse.failure(403, "用户被限制参与抽奖活动");
        }

        // 检查IP黑名单
        if (isIpInBlacklist(context.getRequest().getClientIp())) {
            log.warn("IP在黑名单中: clientIp={}", context.getRequest().getClientIp());
            context.setInBlacklist(true);
            return LotteryResponse.failure(403, "当前网络被限制参与抽奖活动");
        }

        context.setInBlacklist(false);
        log.debug("黑名单检查通过: userId={}, clientIp={}",
                context.getUserId(), context.getRequest().getClientIp());
        return null;
    }

    /**
     * 检查用户是否在黑名单中
     * @param userId 用户ID
     * @return 是否在黑名单中
     */
    private boolean isUserInBlacklist(Long userId) {
        if (blacklistUserIds == null || blacklistUserIds.trim().isEmpty()) {
            return false;
        }

        Set<String> blacklistSet = new HashSet<>(Arrays.asList(blacklistUserIds.split(",")));
        return blacklistSet.contains(userId.toString());
    }

    /**
     * 检查IP是否在黑名单中
     * @param clientIp 客户端IP
     * @return 是否在黑名单中
     */
    private boolean isIpInBlacklist(String clientIp) {
        if (blacklistIps == null || blacklistIps.trim().isEmpty() || clientIp == null) {
            return false;
        }

        Set<String> blacklistSet = new HashSet<>(Arrays.asList(blacklistIps.split(",")));
        return blacklistSet.contains(clientIp.trim());
    }

    @Override
    protected String getHandlerName() {
        return "黑名单检查处理器";
    }
}