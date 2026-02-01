package com.example.lottery_demo.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ配置类
 * 配置交换机、队列、绑定关系和消息转换器
 */
@Configuration
public class RabbitMQConfig {

    @Value("${lottery.mq.exchange-name}")
    private String exchangeName;

    @Value("${lottery.mq.prize-notify-queue}")
    private String prizeNotifyQueue;

    @Value("${lottery.mq.reward-notify-queue}")
    private String rewardNotifyQueue;

    @Value("${lottery.mq.dead-letter-exchange}")
    private String deadLetterExchange;

    @Value("${lottery.mq.dead-letter-queue}")
    private String deadLetterQueue;

    /**
     * 消息转换器 - 使用JSON格式
     */
    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /**
     * RabbitTemplate配置
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());

        // 开启发送确认
        template.setConfirmCallback((correlationData, ack, cause) -> {
            if (ack) {
                System.out.println("消息发送成功: " + correlationData);
            } else {
                System.err.println("消息发送失败: " + correlationData + ", 原因: " + cause);
            }
        });

        // 开启返回确认
        template.setReturnsCallback(returned -> {
            System.err.println("消息被退回: " + returned.getMessage() +
                             ", 回复码: " + returned.getReplyCode() +
                             ", 回复文本: " + returned.getReplyText() +
                             ", 交换机: " + returned.getExchange() +
                             ", 路由键: " + returned.getRoutingKey());
        });

        return template;
    }

    /**
     * 监听器容器工厂配置
     */
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter());

        // 设置并发消费者数量
        factory.setConcurrentConsumers(3);
        factory.setMaxConcurrentConsumers(10);

        // 设置预取数量
        factory.setPrefetchCount(1);

        return factory;
    }

    /**
     * 主交换机 - Topic类型
     */
    @Bean
    public TopicExchange lotteryExchange() {
        return ExchangeBuilder
                .topicExchange(exchangeName)
                .durable(true)
                .build();
    }

    /**
     * 死信交换机
     */
    @Bean
    public DirectExchange deadLetterExchange() {
        return ExchangeBuilder
                .directExchange(deadLetterExchange)
                .durable(true)
                .build();
    }

    /**
     * 中奖通知队列
     */
    @Bean
    public Queue prizeNotifyQueue() {
        return QueueBuilder
                .durable(prizeNotifyQueue)
                .withArgument("x-dead-letter-exchange", deadLetterExchange)
                .withArgument("x-dead-letter-routing-key", "dead.letter")
                .withArgument("x-message-ttl", 300000) // 5分钟TTL
                .build();
    }

    /**
     * 行为返利通知队列
     */
    @Bean
    public Queue rewardNotifyQueue() {
        return QueueBuilder
                .durable(rewardNotifyQueue)
                .withArgument("x-dead-letter-exchange", deadLetterExchange)
                .withArgument("x-dead-letter-routing-key", "dead.letter")
                .withArgument("x-message-ttl", 300000) // 5分钟TTL
                .build();
    }

    /**
     * 死信队列
     */
    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder
                .durable(deadLetterQueue)
                .build();
    }

    /**
     * 中奖通知队列绑定
     */
    @Bean
    public Binding prizeNotifyBinding() {
        return BindingBuilder
                .bind(prizeNotifyQueue())
                .to(lotteryExchange())
                .with("lottery.prize.notify");
    }

    /**
     * 行为返利通知队列绑定
     */
    @Bean
    public Binding rewardNotifyBinding() {
        return BindingBuilder
                .bind(rewardNotifyQueue())
                .to(lotteryExchange())
                .with("lottery.reward.notify");
    }

    /**
     * 死信队列绑定
     */
    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder
                .bind(deadLetterQueue())
                .to(deadLetterExchange())
                .with("dead.letter");
    }
}