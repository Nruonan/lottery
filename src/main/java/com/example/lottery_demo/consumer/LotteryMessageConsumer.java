package com.example.lottery_demo.consumer;

import com.example.lottery_demo.dto.PrizeNotifyMessage;
import com.example.lottery_demo.dto.RewardNotifyMessage;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 消息消费者
 * 处理中奖通知和行为返利消息
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LotteryMessageConsumer {

    /**
     * 处理中奖通知消息
     * @param message 中奖通知消息
     * @param channel 消息通道
     * @param amqpMessage AMQP消息
     */
    @RabbitListener(queues = "${lottery.mq.prize-notify-queue}")
    public void handlePrizeNotifyMessage(PrizeNotifyMessage message, Channel channel, Message amqpMessage) {
        long deliveryTag = amqpMessage.getMessageProperties().getDeliveryTag();

        try {
            log.info("收到中奖通知消息: messageId={}, lotteryRecordId={}, userId={}, productName={}",
                    message.getMessageId(), message.getLotteryRecordId(),
                    message.getUserId(), message.getProductName());

            // 检查消息幂等性
            if (isDuplicateMessage(message.getMessageId())) {
                log.warn("重复的中奖通知消息: messageId={}", message.getMessageId());
                channel.basicAck(deliveryTag, false);
                return;
            }

            // 处理中奖通知业务逻辑
            boolean success = processPrizeNotification(message);

            if (success) {
                // 确认消息
                channel.basicAck(deliveryTag, false);
                log.info("中奖通知消息处理成功: messageId={}", message.getMessageId());
            } else {
                // 拒绝消息，重新入队
                channel.basicNack(deliveryTag, false, true);
                log.error("中奖通知消息处理失败，重新入队: messageId={}", message.getMessageId());
            }

        } catch (Exception e) {
            log.error("处理中奖通知消息异常: messageId={}", message.getMessageId(), e);
            try {
                // 拒绝消息，重新入队
                channel.basicNack(deliveryTag, false, true);
            } catch (IOException ioException) {
                log.error("拒绝消息失败", ioException);
            }
        }
    }

    /**
     * 处理行为返利通知消息
     * @param message 行为返利通知消息
     * @param channel 消息通道
     * @param amqpMessage AMQP消息
     */
    @RabbitListener(queues = "${lottery.mq.reward-notify-queue}")
    public void handleRewardNotifyMessage(RewardNotifyMessage message, Channel channel, Message amqpMessage) {
        long deliveryTag = amqpMessage.getMessageProperties().getDeliveryTag();

        try {
            log.info("收到行为返利通知消息: messageId={}, businessId={}, userId={}, rewardAmount={}",
                    message.getMessageId(), message.getBusinessId(),
                    message.getUserId(), message.getRewardAmount());

            // 检查消息幂等性
            if (isDuplicateMessage(message.getMessageId())) {
                log.warn("重复的行为返利通知消息: messageId={}", message.getMessageId());
                channel.basicAck(deliveryTag, false);
                return;
            }

            // 处理行为返利业务逻辑
            boolean success = processRewardNotification(message);

            if (success) {
                // 确认消息
                channel.basicAck(deliveryTag, false);
                log.info("行为返利通知消息处理成功: messageId={}", message.getMessageId());
            } else {
                // 拒绝消息，重新入队
                channel.basicNack(deliveryTag, false, true);
                log.error("行为返利通知消息处理失败，重新入队: messageId={}", message.getMessageId());
            }

        } catch (Exception e) {
            log.error("处理行为返利通知消息异常: messageId={}", message.getMessageId(), e);
            try {
                // 拒绝消息，重新入队
                channel.basicNack(deliveryTag, false, true);
            } catch (IOException ioException) {
                log.error("拒绝消息失败", ioException);
            }
        }
    }

    /**
     * 处理死信队列消息
     * @param message 消息内容
     * @param channel 消息通道
     * @param amqpMessage AMQP消息
     */
    @RabbitListener(queues = "${lottery.mq.dead-letter-queue}")
    public void handleDeadLetterMessage(Object message, Channel channel, Message amqpMessage) {
        long deliveryTag = amqpMessage.getMessageProperties().getDeliveryTag();

        try {
            log.error("收到死信消息: message={}, routingKey={}",
                    message, amqpMessage.getMessageProperties().getReceivedRoutingKey());

            // 记录死信消息到数据库或发送告警
            recordDeadLetterMessage(message, amqpMessage);

            // 确认死信消息
            channel.basicAck(deliveryTag, false);

        } catch (Exception e) {
            log.error("处理死信消息异常", e);
            try {
                channel.basicAck(deliveryTag, false);
            } catch (IOException ioException) {
                log.error("确认死信消息失败", ioException);
            }
        }
    }

    /**
     * 检查消息是否重复
     * @param messageId 消息ID
     * @return 是否重复
     */
    private boolean isDuplicateMessage(String messageId) {
        // 这里可以使用Redis或数据库来检查消息是否已经处理过
        // 简单实现：使用Redis的SET命令，设置过期时间
        // 实际项目中需要注入RedisService来实现
        return false;
    }

    /**
     * 处理中奖通知业务逻辑
     * @param message 中奖通知消息
     * @return 是否处理成功
     */
    private boolean processPrizeNotification(PrizeNotifyMessage message) {
        try {
            // 实际业务逻辑：
            // 1. 发送短信通知用户中奖
            // 2. 发送邮件通知
            // 3. 推送APP消息
            // 4. 更新用户积分或余额
            // 5. 记录通知日志

            log.info("开始处理中奖通知: userId={}, productName={}",
                    message.getUserId(), message.getProductName());

            // 模拟发送短信
            if (message.getUserPhone() != null && !message.getUserPhone().isEmpty()) {
                sendSmsNotification(message);
            }

            // 模拟发送邮件
            if (message.getUserEmail() != null && !message.getUserEmail().isEmpty()) {
                sendEmailNotification(message);
            }

            // 模拟推送消息
            sendPushNotification(message);

            log.info("中奖通知处理完成: userId={}, productName={}",
                    message.getUserId(), message.getProductName());

            return true;
        } catch (Exception e) {
            log.error("处理中奖通知失败: userId={}, productName={}",
                    message.getUserId(), message.getProductName(), e);
            return false;
        }
    }

    /**
     * 处理行为返利业务逻辑
     * @param message 行为返利通知消息
     * @return 是否处理成功
     */
    private boolean processRewardNotification(RewardNotifyMessage message) {
        try {
            // 实际业务逻辑：
            // 1. 更新用户积分或余额
            // 2. 记录返利流水
            // 3. 发送通知消息
            // 4. 更新用户等级

            log.info("开始处理行为返利: userId={}, rewardAmount={}, rewardType={}",
                    message.getUserId(), message.getRewardAmount(), message.getRewardType());

            // 模拟更新用户余额
            updateUserBalance(message);

            // 模拟记录返利流水
            recordRewardTransaction(message);

            // 模拟发送通知
            if (message.getUserPhone() != null && !message.getUserPhone().isEmpty()) {
                sendRewardSmsNotification(message);
            }

            log.info("行为返利处理完成: userId={}, rewardAmount={}",
                    message.getUserId(), message.getRewardAmount());

            return true;
        } catch (Exception e) {
            log.error("处理行为返利失败: userId={}, rewardAmount={}",
                    message.getUserId(), message.getRewardAmount(), e);
            return false;
        }
    }

    /**
     * 记录死信消息
     * @param message 消息内容
     * @param amqpMessage AMQP消息
     */
    private void recordDeadLetterMessage(Object message, Message amqpMessage) {
        // 记录死信消息到数据库
        // 发送告警通知给运维人员
        log.error("记录死信消息: routingKey={}, message={}",
                amqpMessage.getMessageProperties().getReceivedRoutingKey(), message);
    }

    // 以下是模拟的业务方法，实际项目中需要具体实现

    private void sendSmsNotification(PrizeNotifyMessage message) {
        log.info("发送中奖短信通知: phone={}, productName={}",
                message.getUserPhone(), message.getProductName());
    }

    private void sendEmailNotification(PrizeNotifyMessage message) {
        log.info("发送中奖邮件通知: email={}, productName={}",
                message.getUserEmail(), message.getProductName());
    }

    private void sendPushNotification(PrizeNotifyMessage message) {
        log.info("发送中奖推送通知: userId={}, productName={}",
                message.getUserId(), message.getProductName());
    }

    private void updateUserBalance(RewardNotifyMessage message) {
        log.info("更新用户余额: userId={}, amount={}",
                message.getUserId(), message.getRewardAmount());
    }

    private void recordRewardTransaction(RewardNotifyMessage message) {
        log.info("记录返利流水: userId={}, amount={}, type={}",
                message.getUserId(), message.getRewardAmount(), message.getRewardType());
    }

    private void sendRewardSmsNotification(RewardNotifyMessage message) {
        log.info("发送返利短信通知: phone={}, amount={}",
                message.getUserPhone(), message.getRewardAmount());
    }
}