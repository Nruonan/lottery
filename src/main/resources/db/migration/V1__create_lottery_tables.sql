-- 抽奖系统数据库表结构设计
-- 创建时间: 2026-02-01
-- 设计者: Codex

-- 1. 用户表
CREATE TABLE `t_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username` VARCHAR(50) NOT NULL COMMENT '用户名',
    `phone` VARCHAR(20) COMMENT '手机号',
    `email` VARCHAR(100) COMMENT '邮箱',
    `nickname` VARCHAR(50) COMMENT '昵称',
    `avatar` VARCHAR(255) COMMENT '头像URL',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-正常，0-禁用',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    UNIQUE KEY `uk_phone` (`phone`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 2. 抽奖活动表
CREATE TABLE `t_lottery_activity` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '活动ID',
    `activity_name` VARCHAR(100) NOT NULL COMMENT '活动名称',
    `activity_desc` TEXT COMMENT '活动描述',
    `start_time` DATETIME NOT NULL COMMENT '开始时间',
    `end_time` DATETIME NOT NULL COMMENT '结束时间',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-进行中，2-已结束，0-已停用',
    `max_draw_count` INT NOT NULL DEFAULT 1 COMMENT '每人最大抽奖次数',
    `total_count` INT NOT NULL DEFAULT 0 COMMENT '总抽奖次数',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_status_time` (`status`, `start_time`, `end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='抽奖活动表';

-- 3. 产品表（奖品表）
CREATE TABLE `t_product` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '产品ID',
    `activity_id` BIGINT NOT NULL COMMENT '活动ID',
    `product_name` VARCHAR(100) NOT NULL COMMENT '产品名称',
    `product_desc` TEXT COMMENT '产品描述',
    `product_image` VARCHAR(255) COMMENT '产品图片URL',
    `product_type` TINYINT NOT NULL DEFAULT 1 COMMENT '产品类型：1-实物，2-虚拟物品，3-优惠券，4-积分',
    `product_value` DECIMAL(10,2) COMMENT '产品价值',
    `total_stock` INT NOT NULL DEFAULT 0 COMMENT '总库存',
    `remaining_stock` INT NOT NULL DEFAULT 0 COMMENT '剩余库存',
    `win_probability` DECIMAL(8,6) NOT NULL DEFAULT 0.000000 COMMENT '中奖概率（0-1之间）',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序权重',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-正常，0-下架',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_activity_id` (`activity_id`),
    KEY `idx_status_probability` (`status`, `win_probability`),
    CONSTRAINT `fk_product_activity` FOREIGN KEY (`activity_id`) REFERENCES `t_lottery_activity` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='产品表（奖品表）';

-- 4. 用户抽奖记录表（分区表，移除外键约束以支持分区功能）
CREATE TABLE `t_user_lottery_record` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `activity_id` BIGINT NOT NULL COMMENT '活动ID',
    `product_id` BIGINT COMMENT '中奖产品ID，NULL表示未中奖',
    `lottery_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '抽奖时间',
    `is_winner` TINYINT NOT NULL DEFAULT 0 COMMENT '是否中奖：1-中奖，0-未中奖',
    `prize_status` TINYINT NOT NULL DEFAULT 0 COMMENT '奖品状态：0-待发放，1-已发放，2-发放失败',
    `request_id` VARCHAR(64) NOT NULL COMMENT '请求唯一标识，用于幂等性控制',
    `client_ip` VARCHAR(45) COMMENT '客户端IP',
    `user_agent` VARCHAR(500) COMMENT '用户代理',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    -- 修复点1：主键必须包含分区键 lottery_time
    PRIMARY KEY (`id`, `lottery_time`),

    -- 修复点2：唯一索引必须包含分区键 lottery_time
    UNIQUE KEY `uk_request_id` (`request_id`, `lottery_time`),

    KEY `idx_user_activity` (`user_id`, `activity_id`),
    KEY `idx_activity_time` (`activity_id`, `lottery_time`),
    KEY `idx_product_status` (`product_id`, `prize_status`),
    KEY `idx_lottery_time` (`lottery_time`)
    -- 注意：分区表不支持外键约束，数据完整性通过应用层保证
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户抽奖记录表（按月分区）'
PARTITION BY RANGE (TO_DAYS(lottery_time)) (
    PARTITION p202601 VALUES LESS THAN (TO_DAYS('2026-02-01')),
    PARTITION p202602 VALUES LESS THAN (TO_DAYS('2026-03-01')),
    PARTITION p202603 VALUES LESS THAN (TO_DAYS('2026-04-01')),
    PARTITION p202604 VALUES LESS THAN (TO_DAYS('2026-05-01')),
    PARTITION p202605 VALUES LESS THAN (TO_DAYS('2026-06-01')),
    PARTITION p202606 VALUES LESS THAN (TO_DAYS('2026-07-01')),
    PARTITION p_future VALUES LESS THAN MAXVALUE
);

-- 5. 任务表（MQ补偿任务）
CREATE TABLE `t_compensation_task` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '任务ID',
    `task_type` VARCHAR(50) NOT NULL COMMENT '任务类型：PRIZE_NOTIFY-中奖通知，REWARD_NOTIFY-行为返利',
    `business_id` VARCHAR(100) NOT NULL COMMENT '业务ID（如抽奖记录ID）',
    `task_data` JSON NOT NULL COMMENT '任务数据（JSON格式）',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '任务状态：0-待处理，1-处理中，2-成功，3-失败',
    `retry_count` INT NOT NULL DEFAULT 0 COMMENT '重试次数',
    `max_retry_count` INT NOT NULL DEFAULT 3 COMMENT '最大重试次数',
    `next_retry_time` DATETIME COMMENT '下次重试时间',
    `error_message` TEXT COMMENT '错误信息',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `complete_time` DATETIME COMMENT '完成时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_type_business` (`task_type`, `business_id`),
    KEY `idx_status_retry_time` (`status`, `next_retry_time`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='补偿任务表';

-- 6. 用户抽奖限制表
CREATE TABLE `t_user_lottery_limit` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '限制ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `activity_id` BIGINT NOT NULL COMMENT '活动ID',
    `draw_count` INT NOT NULL DEFAULT 0 COMMENT '已抽奖次数',
    `last_draw_time` DATETIME COMMENT '最后抽奖时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_activity` (`user_id`, `activity_id`),
    KEY `idx_activity_id` (`activity_id`),
    CONSTRAINT `fk_limit_user` FOREIGN KEY (`user_id`) REFERENCES `t_user` (`id`),
    CONSTRAINT `fk_limit_activity` FOREIGN KEY (`activity_id`) REFERENCES `t_lottery_activity` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户抽奖限制表';

-- 7. 库存变更日志表
CREATE TABLE `t_stock_change_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    `product_id` BIGINT NOT NULL COMMENT '产品ID',
    `change_type` TINYINT NOT NULL COMMENT '变更类型：1-扣减，2-回滚，3-补充',
    `change_amount` INT NOT NULL COMMENT '变更数量',
    `before_stock` INT NOT NULL COMMENT '变更前库存',
    `after_stock` INT NOT NULL COMMENT '变更后库存',
    `business_id` VARCHAR(100) COMMENT '业务ID（如抽奖记录ID）',
    `operator` VARCHAR(50) COMMENT '操作者',
    `remark` VARCHAR(255) COMMENT '备注',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_product_id` (`product_id`),
    KEY `idx_business_id` (`business_id`),
    KEY `idx_create_time` (`create_time`),
    CONSTRAINT `fk_stock_log_product` FOREIGN KEY (`product_id`) REFERENCES `t_product` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存变更日志表';

-- 8. 系统配置表
CREATE TABLE `t_system_config` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '配置ID',
    `config_key` VARCHAR(100) NOT NULL COMMENT '配置键',
    `config_value` TEXT NOT NULL COMMENT '配置值',
    `config_desc` VARCHAR(255) COMMENT '配置描述',
    `config_type` VARCHAR(20) NOT NULL DEFAULT 'STRING' COMMENT '配置类型：STRING,NUMBER,BOOLEAN,JSON',
    `is_encrypted` TINYINT NOT NULL DEFAULT 0 COMMENT '是否加密：1-是，0-否',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';

-- 插入初始配置数据
INSERT INTO `t_system_config` (`config_key`, `config_value`, `config_desc`, `config_type`) VALUES
('lottery.redis.stock.prefix', 'lottery:stock:', 'Redis库存前缀', 'STRING'),
('lottery.redis.lock.prefix', 'lottery:lock:', 'Redis锁前缀', 'STRING'),
('lottery.redis.user.limit.prefix', 'lottery:user:limit:', '用户限制前缀', 'STRING'),
('lottery.mq.exchange.name', 'lottery.exchange', 'MQ交换机名称', 'STRING'),
('lottery.mq.queue.prize.notify', 'lottery.prize.notify', '中奖通知队列', 'STRING'),
('lottery.mq.queue.reward.notify', 'lottery.reward.notify', '返利通知队列', 'STRING'),
('lottery.compensation.max.retry', '3', '补偿任务最大重试次数', 'NUMBER'),
('lottery.compensation.retry.interval', '300', '补偿任务重试间隔（秒）', 'NUMBER');

-- ==========================================
-- 演示数据初始化
-- ==========================================

-- 1. 插入用户数据
INSERT INTO `t_user` (`username`, `phone`, `email`, `nickname`, `status`) VALUES
('user_codex', '13800138000', 'codex@example.com', 'CodeMaster', 1),
('user_lucky', '13900139000', 'lucky@example.com', 'LuckyDog', 1),
('user_guest', '13700137000', 'guest@example.com', 'Visitor', 1);

-- 2. 插入活动数据 (2026年春节活动)
INSERT INTO `t_lottery_activity` (`activity_name`, `activity_desc`, `start_time`, `end_time`, `status`, `max_draw_count`, `total_count`) VALUES
('2026 Spring Festival Lucky Draw', 'New Year Grand Prize Event!', '2026-02-01 00:00:00', '2026-02-15 23:59:59', 1, 5, 0);

-- 3. 插入奖品数据 (关联活动ID 1)
INSERT INTO `t_product` (`activity_id`, `product_name`, `product_desc`, `product_type`, `product_value`, `total_stock`, `remaining_stock`, `win_probability`, `sort_order`, `status`) VALUES
(1, 'iPhone 17 Pro', 'Apple flagship phone', 1, 9999.00, 10, 9, 0.000100, 1, 1),
(1, 'JD Card 100 RMB', 'Shopping card', 2, 100.00, 1000, 999, 0.050000, 2, 1),
(1, 'Thank You', 'Better luck next time', 4, 0.00, 999999, 999999, 0.949900, 3, 1);

-- 4. 模拟抽奖记录 (注意时间要匹配分区，主键包含lottery_time)
-- 假设 user_codex (id=1) 抽中了一台 iPhone (product_id=1)
INSERT INTO `t_user_lottery_record` (`user_id`, `activity_id`, `product_id`, `lottery_time`, `is_winner`, `prize_status`, `request_id`, `client_ip`) VALUES
(1, 1, 1, '2026-02-01 10:00:00', 1, 0, 'req_uuid_001', '192.168.1.101');

-- 假设 user_lucky (id=2) 抽中了 谢谢惠顾 (product_id=3)
INSERT INTO `t_user_lottery_record` (`user_id`, `activity_id`, `product_id`, `lottery_time`, `is_winner`, `prize_status`, `request_id`, `client_ip`) VALUES
(2, 1, 3, '2026-02-01 10:05:00', 0, 0, 'req_uuid_002', '192.168.1.102');

-- 5. 插入对应的库存变更日志 (对应 user_codex 的中奖)
INSERT INTO `t_stock_change_log` (`product_id`, `change_type`, `change_amount`, `before_stock`, `after_stock`, `business_id`, `operator`, `remark`) VALUES
(1, 1, -1, 10, 9, 'req_uuid_001', 'system', 'User win deduction');

-- 6. 插入用户抽奖限制记录
INSERT INTO `t_user_lottery_limit` (`user_id`, `activity_id`, `draw_count`, `last_draw_time`) VALUES
(1, 1, 1, '2026-02-01 10:00:00'),
(2, 1, 1, '2026-02-01 10:05:00');

-- 7. 插入一条补偿任务 (模拟发奖失败需要重试的情况)
INSERT INTO `t_compensation_task` (`task_type`, `business_id`, `task_data`, `status`, `error_message`, `next_retry_time`) VALUES
('PRIZE_NOTIFY', 'req_uuid_001', '{"userId":1, "productId":1, "msg":"Congratulations"}', 0, 'Timeout', DATE_ADD(NOW(), INTERVAL 5 MINUTE));