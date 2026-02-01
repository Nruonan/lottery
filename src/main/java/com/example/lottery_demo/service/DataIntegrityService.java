package com.example.lottery_demo.service;

import com.example.lottery_demo.entity.LotteryActivity;
import com.example.lottery_demo.entity.Product;
import com.example.lottery_demo.entity.User;
import com.example.lottery_demo.entity.UserLotteryRecord;
import com.example.lottery_demo.mapper.LotteryActivityMapper;
import com.example.lottery_demo.mapper.ProductMapper;
import com.example.lottery_demo.mapper.UserLotteryRecordMapper;
import com.example.lottery_demo.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 数据完整性验证服务
 * 用于补偿移除外键约束后的数据一致性检查
 *
 * 注意：由于 t_user_lottery_record 表使用分区策略，无法使用外键约束
 * 因此通过应用层逻辑保证数据完整性
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DataIntegrityService {

    private final UserMapper userMapper;
    private final LotteryActivityMapper activityMapper;
    private final ProductMapper productMapper;
    private final UserLotteryRecordMapper recordMapper;

    /**
     * 验证抽奖记录创建前的数据完整性
     * @param userId 用户ID
     * @param activityId 活动ID
     * @param productId 产品ID（可为null）
     * @return 验证结果，null表示验证通过
     */
    public String validateBeforeCreateRecord(Long userId, Long activityId, Long productId) {
        // 1. 验证用户存在且状态正常
        User user = userMapper.selectById(userId);
        if (user == null) {
            return "用户不存在: userId=" + userId;
        }
        if (user.getStatus() != 1) {
            return "用户状态异常: userId=" + userId + ", status=" + user.getStatus();
        }

        // 2. 验证活动存在且状态正常
        LotteryActivity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            return "活动不存在: activityId=" + activityId;
        }
        if (activity.getStatus() != 1) {
            return "活动状态异常: activityId=" + activityId + ", status=" + activity.getStatus();
        }

        // 3. 验证产品存在且属于该活动（如果有中奖产品）
        if (productId != null) {
            Product product = productMapper.selectById(productId);
            if (product == null) {
                return "产品不存在: productId=" + productId;
            }
            if (!product.getActivityId().equals(activityId)) {
                return "产品不属于该活动: productId=" + productId + ", activityId=" + activityId +
                       ", productActivityId=" + product.getActivityId();
            }
            if (product.getStatus() != 1) {
                return "产品状态异常: productId=" + productId + ", status=" + product.getStatus();
            }
        }

        return null; // 验证通过
    }

    /**
     * 验证抽奖记录的引用完整性
     * @param record 抽奖记录
     * @return 验证结果，null表示验证通过
     */
    public String validateRecordIntegrity(UserLotteryRecord record) {
        return validateBeforeCreateRecord(
            record.getUserId(),
            record.getActivityId(),
            record.getProductId()
        );
    }

    /**
     * 批量检查数据完整性（用于定时任务）
     * @param limit 检查记录数量限制
     * @return 检查结果统计
     */
    public IntegrityCheckResult performIntegrityCheck(int limit) {
        log.info("开始执行数据完整性检查，限制记录数: {}", limit);

        IntegrityCheckResult result = new IntegrityCheckResult();

        try {
            // 获取最近的抽奖记录进行检查
            var records = recordMapper.findRecentRecordsForIntegrityCheck(limit);
            result.totalChecked = records.size();

            for (UserLotteryRecord record : records) {
                String error = validateRecordIntegrity(record);
                if (error != null) {
                    result.errorCount++;
                    result.addError(record.getId(), error);
                    log.warn("数据完整性检查发现问题: recordId={}, error={}", record.getId(), error);
                }
            }

            result.successCount = result.totalChecked - result.errorCount;

            log.info("数据完整性检查完成: 总计={}, 成功={}, 错误={}",
                    result.totalChecked, result.successCount, result.errorCount);

        } catch (Exception e) {
            log.error("数据完整性检查异常", e);
            result.exception = e.getMessage();
        }

        return result;
    }

    /**
     * 检查孤立记录（引用的实体已被删除）
     * @return 孤立记录统计
     */
    public OrphanRecordResult checkOrphanRecords() {
        log.info("开始检查孤立记录");

        OrphanRecordResult result = new OrphanRecordResult();

        try {
            // 检查引用不存在用户的记录
            result.orphanUserRecords = recordMapper.countRecordsWithNonExistentUsers();

            // 检查引用不存在活动的记录
            result.orphanActivityRecords = recordMapper.countRecordsWithNonExistentActivities();

            // 检查引用不存在产品的记录
            result.orphanProductRecords = recordMapper.countRecordsWithNonExistentProducts();

            result.totalOrphanRecords = result.orphanUserRecords +
                                      result.orphanActivityRecords +
                                      result.orphanProductRecords;

            log.info("孤立记录检查完成: 用户={}, 活动={}, 产品={}, 总计={}",
                    result.orphanUserRecords, result.orphanActivityRecords,
                    result.orphanProductRecords, result.totalOrphanRecords);

        } catch (Exception e) {
            log.error("孤立记录检查异常", e);
            result.exception = e.getMessage();
        }

        return result;
    }

    /**
     * 数据完整性检查结果
     */
    public static class IntegrityCheckResult {
        public int totalChecked = 0;
        public int successCount = 0;
        public int errorCount = 0;
        public String exception;
        private final StringBuilder errors = new StringBuilder();

        public void addError(Long recordId, String error) {
            if (errors.length() > 0) {
                errors.append("; ");
            }
            errors.append("recordId=").append(recordId).append(": ").append(error);
        }

        public String getErrors() {
            return errors.toString();
        }

        public boolean hasErrors() {
            return errorCount > 0 || exception != null;
        }
    }

    /**
     * 孤立记录检查结果
     */
    public static class OrphanRecordResult {
        public long orphanUserRecords = 0;
        public long orphanActivityRecords = 0;
        public long orphanProductRecords = 0;
        public long totalOrphanRecords = 0;
        public String exception;

        public boolean hasOrphans() {
            return totalOrphanRecords > 0;
        }
    }
}