package com.example.lottery_demo.service;

import com.example.lottery_demo.dto.PrizeNotifyMessage;
import com.example.lottery_demo.dto.RewardNotifyMessage;
import com.example.lottery_demo.entity.CompensationTask;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 消息发送服务
 * 负责发送MQ消息和创建补偿任务
 */
@Slf4j
@Service
public class MessageSendService {

    private final RabbitTemplate rabbitTemplate;
    private final CompensationTaskService compensationTaskService;
    private final ObjectMapper objectMapper;

    @Value("${lottery.mq.exchange-name}")
    private String exchangeName;

    // 使用@Lazy注解打破循环依赖
    public MessageSendService(RabbitTemplate rabbitTemplate,
                             @Lazy CompensationTaskService compensationTaskService,
                             ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.compensationTaskService = compensationTaskService;
        this.objectMapper = objectMapper;
    }

    /**
     * 发送中奖通知消息
     * @param message 中奖通知消息
     * @return 是否发送成功
     */
    @Transactional
    public boolean sendPrizeNotifyMessage(PrizeNotifyMessage message) {
        try {
            // 设置消息ID和创建时间
            if (message.getMessageId() == null) {
                message.setMessageId(UUID.randomUUID().toString());
            }
            if (message.getCreateTime() == null) {
                message.setCreateTime(LocalDateTime.now());
            }

            // 创建补偿任务
            CompensationTask task = createCompensationTask(
                    "PRIZE_NOTIFY",
                    message.getLotteryRecordId().toString(),
                    message
            );
            compensationTaskService.createTask(task);

            // 发送消息
            rabbitTemplate.convertAndSend(
                    exchangeName,
                    "lottery.prize.notify",
                    message
            );

            log.info("中奖通知消息发送成功: messageId={}, lotteryRecordId={}, userId={}",
                    message.getMessageId(), message.getLotteryRecordId(), message.getUserId());

            // 更新补偿任务状态为成功
            compensationTaskService.updateTaskStatus(task.getId(), 2, null);

            return true;
        } catch (Exception e) {
            log.error("中奖通知消息发送失败: messageId={}, lotteryRecordId={}, userId={}",
                    message.getMessageId(), message.getLotteryRecordId(), message.getUserId(), e);

            // 更新补偿任务状态为失败
            try {
                CompensationTask task = compensationTaskService.findByTypeAndBusinessId(
                        "PRIZE_NOTIFY", message.getLotteryRecordId().toString());
                if (task != null) {
                    compensationTaskService.updateTaskStatus(task.getId(), 3, e.getMessage());
                }
            } catch (Exception ex) {
                log.error("更新补偿任务状态失败", ex);
            }

            return false;
        }
    }

    /**
     * 发送行为返利通知消息
     * @param message 行为返利通知消息
     * @return 是否发送成功
     */
    @Transactional
    public boolean sendRewardNotifyMessage(RewardNotifyMessage message) {
        try {
            // 设置消息ID和创建时间
            if (message.getMessageId() == null) {
                message.setMessageId(UUID.randomUUID().toString());
            }
            if (message.getCreateTime() == null) {
                message.setCreateTime(LocalDateTime.now());
            }

            // 创建补偿任务
            CompensationTask task = createCompensationTask(
                    "REWARD_NOTIFY",
                    message.getBusinessId(),
                    message
            );
            compensationTaskService.createTask(task);

            // 发送消息
            rabbitTemplate.convertAndSend(
                    exchangeName,
                    "lottery.reward.notify",
                    message
            );

            log.info("行为返利通知消息发送成功: messageId={}, businessId={}, userId={}",
                    message.getMessageId(), message.getBusinessId(), message.getUserId());

            // 更新补偿任务状态为成功
            compensationTaskService.updateTaskStatus(task.getId(), 2, null);

            return true;
        } catch (Exception e) {
            log.error("行为返利通知消息发送失败: messageId={}, businessId={}, userId={}",
                    message.getMessageId(), message.getBusinessId(), message.getUserId(), e);

            // 更新补偿任务状态为失败
            try {
                CompensationTask task = compensationTaskService.findByTypeAndBusinessId(
                        "REWARD_NOTIFY", message.getBusinessId());
                if (task != null) {
                    compensationTaskService.updateTaskStatus(task.getId(), 3, e.getMessage());
                }
            } catch (Exception ex) {
                log.error("更新补偿任务状态失败", ex);
            }

            return false;
        }
    }

    /**
     * 重新发送中奖通知消息（用于补偿）
     * @param task 补偿任务
     * @return 是否发送成功
     */
    public boolean resendPrizeNotifyMessage(CompensationTask task) {
        try {
            PrizeNotifyMessage message = objectMapper.readValue(task.getTaskData(), PrizeNotifyMessage.class);
            message.setRetryCount(task.getRetryCount());

            // 发送消息
            rabbitTemplate.convertAndSend(
                    exchangeName,
                    "lottery.prize.notify",
                    message
            );

            log.info("中奖通知消息重发成功: taskId={}, messageId={}, retryCount={}",
                    task.getId(), message.getMessageId(), task.getRetryCount());

            return true;
        } catch (Exception e) {
            log.error("中奖通知消息重发失败: taskId={}, retryCount={}",
                    task.getId(), task.getRetryCount(), e);
            return false;
        }
    }

    /**
     * 重新发送行为返利通知消息（用于补偿）
     * @param task 补偿任务
     * @return 是否发送成功
     */
    public boolean resendRewardNotifyMessage(CompensationTask task) {
        try {
            RewardNotifyMessage message = objectMapper.readValue(task.getTaskData(), RewardNotifyMessage.class);
            message.setRetryCount(task.getRetryCount());

            // 发送消息
            rabbitTemplate.convertAndSend(
                    exchangeName,
                    "lottery.reward.notify",
                    message
            );

            log.info("行为返利通知消息重发成功: taskId={}, messageId={}, retryCount={}",
                    task.getId(), message.getMessageId(), task.getRetryCount());

            return true;
        } catch (Exception e) {
            log.error("行为返利通知消息重发失败: taskId={}, retryCount={}",
                    task.getId(), task.getRetryCount(), e);
            return false;
        }
    }

    /**
     * 创建补偿任务
     * @param taskType 任务类型
     * @param businessId 业务ID
     * @param messageData 消息数据
     * @return 补偿任务
     */
    private CompensationTask createCompensationTask(String taskType, String businessId, Object messageData) {
        try {
            CompensationTask task = new CompensationTask();
            task.setTaskType(taskType);
            task.setBusinessId(businessId);
            task.setTaskData(objectMapper.writeValueAsString(messageData));
            task.setStatus(1); // 处理中
            task.setRetryCount(0);
            task.setMaxRetryCount(3);
            return task;
        } catch (JsonProcessingException e) {
            log.error("创建补偿任务失败: taskType={}, businessId={}", taskType, businessId, e);
            throw new RuntimeException("创建补偿任务失败", e);
        }
    }
}