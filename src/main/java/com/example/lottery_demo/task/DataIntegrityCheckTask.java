package com.example.lottery_demo.task;

import com.example.lottery_demo.service.DataIntegrityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 数据完整性检查定时任务
 * 用于定期检查数据一致性，补偿移除外键约束后的数据完整性保障
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "lottery.data-integrity.enabled", havingValue = "true", matchIfMissing = true)
public class DataIntegrityCheckTask {

    private final DataIntegrityService dataIntegrityService;

    /**
     * 每小时执行一次数据完整性检查
     * 检查最近1000条记录的数据完整性
     */
    @Scheduled(cron = "0 0/1 * * * ?") // 每分钟整点执行
    public void performHourlyIntegrityCheck() {
        log.info("开始执行每小时数据完整性检查");

        try {
            DataIntegrityService.IntegrityCheckResult result =
                dataIntegrityService.performIntegrityCheck(1000);

            if (result.hasErrors()) {
                log.error("数据完整性检查发现问题: 总计={}, 成功={}, 错误={}, 异常={}, 详情={}",
                        result.totalChecked, result.successCount, result.errorCount,
                        result.exception, result.getErrors());
            } else {
                log.info("数据完整性检查通过: 总计={}, 成功={}",
                        result.totalChecked, result.successCount);
            }

        } catch (Exception e) {
            log.error("数据完整性检查任务执行异常", e);
        }
    }

    /**
     * 每天凌晨2点执行孤立记录检查
     * 检查引用已删除实体的记录
     */
    @Scheduled(cron = "0 0 2 * * ?") // 每天凌晨2点执行
    public void performDailyOrphanCheck() {
        log.info("开始执行每日孤立记录检查");

        try {
            DataIntegrityService.OrphanRecordResult result =
                dataIntegrityService.checkOrphanRecords();

            if (result.hasOrphans()) {
                log.warn("发现孤立记录: 用户={}, 活动={}, 产品={}, 总计={}, 异常={}",
                        result.orphanUserRecords, result.orphanActivityRecords,
                        result.orphanProductRecords, result.totalOrphanRecords,
                        result.exception);
            } else {
                log.info("孤立记录检查通过: 无孤立记录");
            }

        } catch (Exception e) {
            log.error("孤立记录检查任务执行异常", e);
        }
    }

    /**
     * 每周日凌晨3点执行全面数据完整性检查
     * 检查更大范围的数据
     */
    @Scheduled(cron = "0 0 3 ? * SUN") // 每周日凌晨3点执行
    public void performWeeklyFullCheck() {
        log.info("开始执行每周全面数据完整性检查");

        try {
            // 检查更多记录
            DataIntegrityService.IntegrityCheckResult integrityResult =
                dataIntegrityService.performIntegrityCheck(10000);

            DataIntegrityService.OrphanRecordResult orphanResult =
                dataIntegrityService.checkOrphanRecords();

            // 记录详细结果
            log.info("每周全面检查完成 - 完整性检查: 总计={}, 成功={}, 错误={}",
                    integrityResult.totalChecked, integrityResult.successCount, integrityResult.errorCount);

            log.info("每周全面检查完成 - 孤立记录检查: 用户={}, 活动={}, 产品={}, 总计={}",
                    orphanResult.orphanUserRecords, orphanResult.orphanActivityRecords,
                    orphanResult.orphanProductRecords, orphanResult.totalOrphanRecords);

            if (integrityResult.hasErrors() || orphanResult.hasOrphans()) {
                log.error("每周全面检查发现问题，需要关注数据质量");
            }

        } catch (Exception e) {
            log.error("每周全面数据完整性检查任务执行异常", e);
        }
    }
}