package com.example.lottery_demo.service;

import com.example.lottery_demo.chain.LotteryCheckChainManager;
import com.example.lottery_demo.chain.LotteryCheckContext;
import com.example.lottery_demo.dto.LotteryLuaResult;
import com.example.lottery_demo.dto.LotteryRequest;
import com.example.lottery_demo.dto.LotteryResponse;
import com.example.lottery_demo.dto.PrizeNotifyMessage;
import com.example.lottery_demo.dto.RewardNotifyMessage;
import com.example.lottery_demo.entity.*;
import com.example.lottery_demo.mapper.*;
import com.example.lottery_demo.strategy.LotteryDrawStrategy;
import com.example.lottery_demo.strategy.LotteryStrategyFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 抽奖服务类
 * 实现核心抽奖业务逻辑，集成责任链模式和策略模式
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LotteryService {

    private final UserMapper userMapper;
    private final LotteryActivityMapper activityMapper;
    private final ProductMapper productMapper;
    private final UserLotteryRecordMapper recordMapper;
    private final RedisService redisService;
    private final MessageSendService messageSendService;
    private final DataIntegrityService dataIntegrityService;

    // 新增：责任链管理器和策略工厂
    private final LotteryCheckChainManager chainManager;
    private final LotteryStrategyFactory strategyFactory;

    /**
     * 执行抽奖（新版本，使用责任链模式和策略模式）
     * @param request 抽奖请求
     * @return 抽奖结果
     */
    @Transactional
    public LotteryResponse drawLottery(LotteryRequest request) {
        try {
            log.info("开始执行抽奖: userId={}, activityId={}, requestId={}",
                    request.getUserId(), request.getActivityId(), request.getRequestId());

            // 1. 幂等性检查
            if (request.getRequestId() != null) {
                UserLotteryRecord existingRecord = recordMapper.findByRequestId(request.getRequestId());
                if (existingRecord != null) {
                    log.info("重复请求，返回已有结果: requestId={}", request.getRequestId());
                    return buildResponseFromRecord(existingRecord);
                }
            } else {
                request.setRequestId(UUID.randomUUID().toString());
            }

            // 2. 创建抽奖上下文
            LotteryCheckContext context = new LotteryCheckContext(request);

            // 3. 执行责任链检查
            LotteryResponse checkResult = chainManager.executeCheckChain(context);
            if (checkResult != null) {
                return checkResult; // 检查失败，直接返回
            }

            // 4. 执行抽奖算法（使用策略模式）
            LotteryDrawStrategy strategy = getDrawStrategy(context);
            Product winProduct = strategy.executeDrawAlgorithm(
                    context.getAvailableProducts(),
                    context.getUserId(),
                    context.getActivityId()
            );
            boolean isWinner = winProduct != null;

            // 5. 使用统一lua脚本处理中奖逻辑
            LotteryResponse drawResult = processWinningLogic(context, winProduct, isWinner);
            if (drawResult != null) {
                return drawResult; // 处理失败，返回结果
            }

            // 6. 保存抽奖记录
            UserLotteryRecord record = createLotteryRecord(request, context.getUser(), context.getActivity(), winProduct, isWinner);
            recordMapper.insert(record);

            // 7. 发送异步消息
            if (isWinner) {
                sendPrizeNotification(record, context.getUser(), winProduct);
            }
            sendRewardNotification(record, context.getUser(), context.getActivity());

            // 8. 计算剩余抽奖次数
            long usedCount = recordMapper.countByUserIdAndActivityId(request.getUserId(), request.getActivityId());
            int remainingCount = Math.max(0, context.getActivity().getMaxDrawCount() - (int) usedCount);

            // 9. 释放分布式锁
            chainManager.releaseLockIfNeeded(context);

            // 10. 构建响应
            LotteryResponse response = buildSuccessResponse(record, winProduct, remainingCount);

            log.info("抽奖执行完成: userId={}, activityId={}, isWinner={}, productId={}, strategy={}",
                    request.getUserId(), request.getActivityId(), isWinner,
                    winProduct != null ? winProduct.getId() : null, strategy.getStrategyName());

            return response;

        } catch (Exception e) {
            log.error("抽奖执行异常: userId={}, activityId={}",
                    request.getUserId(), request.getActivityId(), e);
            return LotteryResponse.failure(500, "系统异常，请稍后重试");
        }
    }

    /**
     * 获取抽奖策略
     * @param context 抽奖上下文
     * @return 抽奖策略
     */
    private LotteryDrawStrategy getDrawStrategy(LotteryCheckContext context) {
        // 可以根据活动配置、用户等级等因素选择不同的策略
        // 目前根据用户等级选择策略
        Integer userLevel = context.getUser().getUserLevel();
        return strategyFactory.getStrategyByUserLevel(userLevel);
    }

    /**
     * 处理中奖逻辑（使用统一lua脚本）
     * @param context 抽奖上下文
     * @param winProduct 中奖产品
     * @param isWinner 是否中奖
     * @return 处理结果，null表示成功
     */
    private LotteryResponse processWinningLogic(LotteryCheckContext context, Product winProduct, boolean isWinner) {
        if (!isWinner) {
            // 未中奖，只需要释放锁
            chainManager.releaseLockIfNeeded(context);
            return null;
        }

        // 中奖，使用统一lua脚本扣减库存
        LotteryLuaResult luaResult = redisService.executeCompleteDrawScript(
                context.getUserId(),
                context.getActivityId(),
                context.getActivity().getMaxDrawCount(),
                winProduct.getId(),
                context.getRequestId(),
                context.getLockValue()
        );

        if (luaResult.isError()) {
            log.error("统一lua脚本执行异常: userId={}, activityId={}, message={}",
                    context.getUserId(), context.getActivityId(), luaResult.getMessage());
            chainManager.releaseLockIfNeeded(context);
            return LotteryResponse.failure(500, "系统异常，请稍后重试");
        }

        if (luaResult.isFailed()) {
            if (luaResult.getData().isStockInsufficient()) {
                log.warn("库存不足，改为未中奖: userId={}, activityId={}, productId={}",
                        context.getUserId(), context.getActivityId(), winProduct.getId());
                // 库存不足时，需要将中奖状态改为未中奖
                return null; // 继续处理，但winProduct会被设为null
            } else {
                log.warn("统一lua脚本执行失败: userId={}, activityId={}, message={}",
                        context.getUserId(), context.getActivityId(), luaResult.getMessage());
                chainManager.releaseLockIfNeeded(context);
                return LotteryResponse.failure(403, luaResult.getMessage());
            }
        }

        log.info("中奖逻辑处理成功: userId={}, activityId={}, productId={}",
                context.getUserId(), context.getActivityId(), winProduct.getId());
        return null;
    }

    /**
     * 验证抽奖请求（保留兼容性）
     */
    private LotteryResponse validateRequest(LotteryRequest request) {
        if (request.getUserId() == null) {
            return LotteryResponse.failure(400, "用户ID不能为空");
        }
        if (request.getActivityId() == null) {
            return LotteryResponse.failure(400, "活动ID不能为空");
        }
        return null;
    }

    /**
     * 执行抽奖算法（旧版本，保留兼容性）
     */
    private Product executeDrawAlgorithm(List<Product> products) {
        // 使用默认的权重随机策略
        LotteryDrawStrategy defaultStrategy = strategyFactory.getDefaultStrategy();
        return defaultStrategy.executeDrawAlgorithm(products, null, null);
    }

    /**
     * 创建抽奖记录
     */
    private UserLotteryRecord createLotteryRecord(LotteryRequest request, User user,
                                                 LotteryActivity activity, Product winProduct, boolean isWinner) {
        // 数据完整性验证
        String integrityError = dataIntegrityService.validateBeforeCreateRecord(
            user.getId(),
            activity.getId(),
            isWinner ? winProduct.getId() : null
        );

        if (integrityError != null) {
            log.error("数据完整性验证失败: {}", integrityError);
            throw new RuntimeException("数据完整性验证失败: " + integrityError);
        }

        UserLotteryRecord record = new UserLotteryRecord();
        record.setUserId(user.getId());
        record.setActivityId(activity.getId());
        record.setProductId(isWinner ? winProduct.getId() : null);
        record.setLotteryTime(LocalDateTime.now());
        record.setIsWinner(isWinner ? 1 : 0);
        record.setPrizeStatus(isWinner ? 0 : null); // 0-待发放
        record.setRequestId(request.getRequestId());
        record.setClientIp(request.getClientIp());
        record.setUserAgent(request.getUserAgent());

        log.info("创建抽奖记录: userId={}, activityId={}, productId={}, isWinner={}",
                user.getId(), activity.getId(),
                isWinner ? winProduct.getId() : null, isWinner);

        return record;
    }

    /**
     * 发送中奖通知消息
     */
    private void sendPrizeNotification(UserLotteryRecord record, User user, Product product) {
        try {
            PrizeNotifyMessage message = new PrizeNotifyMessage();
            message.setLotteryRecordId(record.getId());
            message.setUserId(user.getId());
            message.setActivityId(record.getActivityId());
            message.setProductId(product.getId());
            message.setProductName(product.getProductName());
            message.setUsername(user.getUsername());
            message.setUserPhone(user.getPhone());
            message.setUserEmail(user.getEmail());
            message.setWinTime(record.getLotteryTime());

            messageSendService.sendPrizeNotifyMessage(message);
        } catch (Exception e) {
            log.error("发送中奖通知消息失败: recordId={}", record.getId(), e);
        }
    }

    /**
     * 发送行为返利通知消息
     */
    private void sendRewardNotification(UserLotteryRecord record, User user, LotteryActivity activity) {
        try {
            RewardNotifyMessage message = new RewardNotifyMessage();
            message.setBusinessId(record.getId().toString());
            message.setUserId(user.getId());
            message.setActivityId(activity.getId());
            message.setRewardType(1); // 1-抽奖返利
            message.setRewardAmount(BigDecimal.valueOf(1.0)); // 固定返利1积分
            message.setRewardDesc("参与抽奖活动返利");
            message.setUsername(user.getUsername());
            message.setUserPhone(user.getPhone());
            message.setActionTime(record.getLotteryTime());

            messageSendService.sendRewardNotifyMessage(message);
        } catch (Exception e) {
            log.error("发送行为返利通知消息失败: recordId={}", record.getId(), e);
        }
    }

    /**
     * 构建成功响应
     */
    private LotteryResponse buildSuccessResponse(UserLotteryRecord record, Product winProduct, int remainingCount) {
        LotteryResponse.PrizeInfo prizeInfo = null;
        if (winProduct != null) {
            prizeInfo = new LotteryResponse.PrizeInfo(
                    winProduct.getId(),
                    winProduct.getProductName(),
                    winProduct.getProductDesc(),
                    winProduct.getProductImage(),
                    winProduct.getProductType(),
                    winProduct.getProductValue() != null ? winProduct.getProductValue().toString() : null
            );
        }

        return LotteryResponse.success(
                record.getIsWinner() == 1,
                prizeInfo,
                record.getId(),
                record.getLotteryTime(),
                remainingCount
        );
    }

    /**
     * 从记录构建响应（用于幂等性返回）
     */
    private LotteryResponse buildResponseFromRecord(UserLotteryRecord record) {
        LotteryResponse.PrizeInfo prizeInfo = null;
        if (record.getProductId() != null) {
            Product product = productMapper.selectById(record.getProductId());
            if (product != null) {
                prizeInfo = new LotteryResponse.PrizeInfo(
                        product.getId(),
                        product.getProductName(),
                        product.getProductDesc(),
                        product.getProductImage(),
                        product.getProductType(),
                        product.getProductValue() != null ? product.getProductValue().toString() : null
                );
            }
        }

        // 计算剩余次数
        long usedCount = recordMapper.countByUserIdAndActivityId(record.getUserId(), record.getActivityId());
        LotteryActivity activity = activityMapper.selectById(record.getActivityId());
        int remainingCount = 0;
        if (activity != null) {
            remainingCount = Math.max(0, activity.getMaxDrawCount() - (int) usedCount);
        }

        return LotteryResponse.success(
                record.getIsWinner() == 1,
                prizeInfo,
                record.getId(),
                record.getLotteryTime(),
                remainingCount
        );
    }

    /**
     * 获取用户抽奖记录
     * @param userId 用户ID
     * @param activityId 活动ID（可选）
     * @return 抽奖记录列表
     */
    public List<UserLotteryRecord> getUserLotteryRecords(Long userId, Long activityId) {
        if (activityId != null) {
            return recordMapper.findByUserIdAndActivityIdOrderByLotteryTimeDescLimit(userId, activityId, 100);
        } else {
            return recordMapper.findByUserIdOrderByLotteryTimeDescLimit(userId, 100);
        }
    }

    /**
     * 获取活动统计信息
     * @param activityId 活动ID
     * @return 统计信息
     */
    public ActivityStatistics getActivityStatistics(Long activityId) {
        long totalDrawCount = recordMapper.countByActivityId(activityId);
        long winCount = recordMapper.countWinRecordsByActivityId(activityId);
        long productCount = productMapper.countByActivityId(activityId);
        long availableProductCount = productMapper.countAvailableProductsByActivityId(activityId);

        return new ActivityStatistics(totalDrawCount, winCount, productCount, availableProductCount);
    }

    /**
     * 活动统计信息
     */
    public static class ActivityStatistics {
        private final long totalDrawCount;
        private final long winCount;
        private final long productCount;
        private final long availableProductCount;

        public ActivityStatistics(long totalDrawCount, long winCount, long productCount, long availableProductCount) {
            this.totalDrawCount = totalDrawCount;
            this.winCount = winCount;
            this.productCount = productCount;
            this.availableProductCount = availableProductCount;
        }

        // Getters
        public long getTotalDrawCount() { return totalDrawCount; }
        public long getWinCount() { return winCount; }
        public long getProductCount() { return productCount; }
        public long getAvailableProductCount() { return availableProductCount; }
        public double getWinRate() {
            return totalDrawCount > 0 ? (double) winCount / totalDrawCount : 0.0;
        }
    }
}