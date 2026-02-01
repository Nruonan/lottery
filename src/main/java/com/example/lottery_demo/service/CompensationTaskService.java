package com.example.lottery_demo.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.lottery_demo.entity.CompensationTask;
import com.example.lottery_demo.mapper.CompensationTaskMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 补偿任务服务
 * 负责补偿任务的创建、更新、重试和定时扫描
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CompensationTaskService {

    private final CompensationTaskMapper compensationTaskMapper;
    private final MessageSendService messageSendService;

    @Value("${lottery.compensation.max-retry:3}")
    private Integer maxRetry;

    @Value("${lottery.compensation.retry-interval:300}")
    private Integer retryInterval;

    /**
     * 创建补偿任务
     * @param task 补偿任务
     * @return 创建的任务
     */
    @Transactional
    public CompensationTask createTask(CompensationTask task) {
        try {
            // 检查是否已存在相同的任务
            CompensationTask existingTask = compensationTaskMapper
                    .findByTaskTypeAndBusinessId(task.getTaskType(), task.getBusinessId());

            if (existingTask != null) {
                log.warn("补偿任务已存在: taskType={}, businessId={}",
                        task.getTaskType(), task.getBusinessId());
                return existingTask;
            }

            // 设置默认值
            if (task.getMaxRetryCount() == null) {
                task.setMaxRetryCount(maxRetry);
            }

            compensationTaskMapper.insert(task);
            log.info("创建补偿任务成功: taskId={}, taskType={}, businessId={}",
                    task.getId(), task.getTaskType(), task.getBusinessId());

            return task;
        } catch (Exception e) {
            log.error("创建补偿任务失败: taskType={}, businessId={}",
                    task.getTaskType(), task.getBusinessId(), e);
            throw new RuntimeException("创建补偿任务失败", e);
        }
    }

    /**
     * 更新任务状态
     * @param taskId 任务ID
     * @param status 状态
     * @param errorMessage 错误信息
     */
    @Transactional
    public void updateTaskStatus(Long taskId, Integer status, String errorMessage) {
        try {
            CompensationTask task = compensationTaskMapper.selectById(taskId);
            if (task != null) {
                task.setStatus(status);
                task.setErrorMessage(errorMessage);

                if (status == 2) { // 成功
                    task.setCompleteTime(LocalDateTime.now());
                } else if (status == 3) { // 失败
                    task.setRetryCount(task.getRetryCount() + 1);
                    if (task.getRetryCount() < task.getMaxRetryCount()) {
                        // 计算下次重试时间
                        task.setNextRetryTime(LocalDateTime.now().plusSeconds(retryInterval));
                        task.setStatus(0); // 重置为待处理状态
                    }
                }

                compensationTaskMapper.updateById(task);
                log.info("更新补偿任务状态成功: taskId={}, status={}, retryCount={}",
                        taskId, status, task.getRetryCount());
            }
        } catch (Exception e) {
            log.error("更新补偿任务状态失败: taskId={}, status={}", taskId, status, e);
        }
    }

    /**
     * 根据类型和业务ID查找任务
     * @param taskType 任务类型
     * @param businessId 业务ID
     * @return 补偿任务
     */
    public CompensationTask findByTypeAndBusinessId(String taskType, String businessId) {
        return compensationTaskMapper.findByTaskTypeAndBusinessId(taskType, businessId);
    }

    /**
     * 获取待重试的任务
     * @param limit 限制数量
     * @return 待重试任务列表
     */
    public List<CompensationTask> getPendingRetryTasks(int limit) {
        Page<CompensationTask> page = new Page<>(1, limit);
        Page<CompensationTask> result = compensationTaskMapper.findPendingRetryTasks(page, LocalDateTime.now());
        return result.getRecords();
    }

    /**
     * 获取失败的任务
     * @param limit 限制数量
     * @return 失败任务列表
     */
    public List<CompensationTask> getFailedTasks(int limit) {
        Page<CompensationTask> page = new Page<>(1, limit);
        Page<CompensationTask> result = compensationTaskMapper.findFailedTasks(page);
        return result.getRecords();
    }

    /**
     * 重试补偿任务
     * @param task 补偿任务
     * @return 是否重试成功
     */
    @Transactional
    public boolean retryTask(CompensationTask task) {
        try {
            log.info("开始重试补偿任务: taskId={}, taskType={}, retryCount={}",
                    task.getId(), task.getTaskType(), task.getRetryCount());

            // 更新任务状态为处理中
            task.setStatus(1);
            compensationTaskMapper.updateById(task);

            boolean success = false;
            switch (task.getTaskType()) {
                case "PRIZE_NOTIFY":
                    success = messageSendService.resendPrizeNotifyMessage(task);
                    break;
                case "REWARD_NOTIFY":
                    success = messageSendService.resendRewardNotifyMessage(task);
                    break;
                default:
                    log.warn("未知的任务类型: {}", task.getTaskType());
                    break;
            }

            // 更新任务状态
            if (success) {
                updateTaskStatus(task.getId(), 2, null);
                log.info("补偿任务重试成功: taskId={}", task.getId());
            } else {
                updateTaskStatus(task.getId(), 3, "重试失败");
                log.error("补偿任务重试失败: taskId={}", task.getId());
            }

            return success;
        } catch (Exception e) {
            log.error("补偿任务重试异常: taskId={}", task.getId(), e);
            updateTaskStatus(task.getId(), 3, e.getMessage());
            return false;
        }
    }

    /**
     * 定时扫描并处理待重试的任务
     * 每分钟执行一次
     */
    @Scheduled(fixedRate = 60000)
    @Transactional
    public void scanAndRetryTasks() {
        try {
            log.debug("开始扫描待重试的补偿任务");

            List<CompensationTask> pendingTasks = getPendingRetryTasks(100);
            if (pendingTasks.isEmpty()) {
                log.debug("没有待重试的补偿任务");
                return;
            }

            log.info("发现 {} 个待重试的补偿任务", pendingTasks.size());

            int successCount = 0;
            int failCount = 0;

            for (CompensationTask task : pendingTasks) {
                try {
                    if (retryTask(task)) {
                        successCount++;
                    } else {
                        failCount++;
                    }
                } catch (Exception e) {
                    log.error("处理补偿任务异常: taskId={}", task.getId(), e);
                    failCount++;
                }
            }

            log.info("补偿任务扫描完成: 总数={}, 成功={}, 失败={}",
                    pendingTasks.size(), successCount, failCount);

        } catch (Exception e) {
            log.error("扫描补偿任务异常", e);
        }
    }

    /**
     * 清理过期的已完成任务
     * 每天凌晨2点执行一次
     */
    @Scheduled(cron = "0 0 2 * * ?")
    @Transactional
    public void cleanupCompletedTasks() {
        try {
            log.info("开始清理过期的已完成补偿任务");

            // 删除7天前已完成的任务
            LocalDateTime expireTime = LocalDateTime.now().minusDays(7);
            int deletedCount = compensationTaskMapper.deleteCompletedTasksBefore(expireTime);

            log.info("清理过期补偿任务完成: 删除数量={}", deletedCount);
        } catch (Exception e) {
            log.error("清理过期补偿任务异常", e);
        }
    }

    /**
     * 获取任务统计信息
     * @return 统计信息
     */
    public TaskStatistics getTaskStatistics() {
        try {
            long pendingCount = compensationTaskMapper.countByStatus(0);
            long processingCount = compensationTaskMapper.countByStatus(1);
            long successCount = compensationTaskMapper.countByStatus(2);
            long failedCount = compensationTaskMapper.countByStatus(3);

            return new TaskStatistics(pendingCount, processingCount, successCount, failedCount);
        } catch (Exception e) {
            log.error("获取任务统计信息失败", e);
            return new TaskStatistics(0, 0, 0, 0);
        }
    }

    /**
     * 任务统计信息
     */
    public static class TaskStatistics {
        private final long pendingCount;
        private final long processingCount;
        private final long successCount;
        private final long failedCount;

        public TaskStatistics(long pendingCount, long processingCount, long successCount, long failedCount) {
            this.pendingCount = pendingCount;
            this.processingCount = processingCount;
            this.successCount = successCount;
            this.failedCount = failedCount;
        }

        // Getters
        public long getPendingCount() { return pendingCount; }
        public long getProcessingCount() { return processingCount; }
        public long getSuccessCount() { return successCount; }
        public long getFailedCount() { return failedCount; }
        public long getTotalCount() { return pendingCount + processingCount + successCount + failedCount; }
    }
}