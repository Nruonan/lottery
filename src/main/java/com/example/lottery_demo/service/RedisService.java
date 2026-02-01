package com.example.lottery_demo.service;

import com.example.lottery_demo.dto.LotteryLuaResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Redis服务类
 * 封装Lua脚本调用和Redis操作
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedisService {
    private final StringRedisTemplate stringRedisTemplate;
//    private final RedisTemplate<String, Object> redisTemplate;
    private final DefaultRedisScript<Long> stockDeductScript;
    private final DefaultRedisScript<Long> stockRollbackScript;
    private final DefaultRedisScript<Long> userLimitCheckScript;
    private final DefaultRedisScript<Long> distributedLockScript;
    private final DefaultRedisScript<Long> releaseLockScript;
    private final DefaultRedisScript<String> lotteryDrawCompleteScript;
    private final ObjectMapper objectMapper;

    @Value("${lottery.redis.stock-prefix}")
    private String stockPrefix;

    @Value("${lottery.redis.lock-prefix}")
    private String lockPrefix;

    @Value("${lottery.redis.user-limit-prefix}")
    private String userLimitPrefix;

    @Value("${lottery.redis.lock-timeout:10}")
    private Integer lockTimeout;

    /**
     * 扣减库存
     * @param productId 产品ID
     * @param deductAmount 扣减数量
     * @param businessId 业务ID
     * @return 1-扣减成功，0-库存不足，-1-产品不存在
     */
    public Long deductStock(Long productId, Integer deductAmount, String businessId) {
        String stockKey = stockPrefix + productId;
        try {
            Long result = stringRedisTemplate.execute(stockDeductScript,
                    Collections.singletonList(stockKey),
                    String.valueOf(deductAmount),
                    String.valueOf(productId),
                    businessId);

            log.info("库存扣减结果: productId={}, deductAmount={}, businessId={}, result={}",
                    productId, deductAmount, businessId, result);
            return result;
        } catch (Exception e) {
            log.error("库存扣减失败: productId={}, deductAmount={}, businessId={}",
                    productId, deductAmount, businessId, e);
            return -1L;
        }
    }

    /**
     * 回滚库存
     * @param productId 产品ID
     * @param rollbackAmount 回滚数量
     * @param businessId 业务ID
     * @return 1-回滚成功，0-回滚失败
     */
    public Long rollbackStock(Long productId, Integer rollbackAmount, String businessId) {
        String stockKey = stockPrefix + productId;
        try {
            Long result = stringRedisTemplate.execute(stockRollbackScript,
                    Collections.singletonList(stockKey),
                    String.valueOf(rollbackAmount),
                    String.valueOf(productId),
                    businessId);

            log.info("库存回滚结果: productId={}, rollbackAmount={}, businessId={}, result={}",
                    productId, rollbackAmount, businessId, result);
            return result;
        } catch (Exception e) {
            log.error("库存回滚失败: productId={}, rollbackAmount={}, businessId={}",
                    productId, rollbackAmount, businessId, e);
            return 0L;
        }
    }

    /**
     * 检查用户抽奖限制
     * @param userId 用户ID
     * @param activityId 活动ID
     * @param maxDrawCount 最大抽奖次数
     * @return 1-可以抽奖，0-超过限制
     */
    public Long checkUserLimit(Long userId, Long activityId, Integer maxDrawCount) {
        String limitKey = userLimitPrefix + userId + ":" + activityId;
        try {
            Long result = stringRedisTemplate.execute(userLimitCheckScript,
                    Collections.singletonList(limitKey),
                    String.valueOf(maxDrawCount),
                    String.valueOf(userId),
                    String.valueOf(activityId));

            log.debug("用户抽奖限制检查: userId={}, activityId={}, maxDrawCount={}, result={}",
                    userId, activityId, maxDrawCount, result);
            return result;
        } catch (Exception e) {
            log.error("用户抽奖限制检查失败: userId={}, activityId={}, maxDrawCount={}",
                    userId, activityId, maxDrawCount, e);
            return 0L;
        }
    }

    /**
     * 获取分布式锁
     * @param lockName 锁名称
     * @param expireSeconds 过期时间（秒）
     * @return 锁值（成功时返回UUID，失败时返回null）
     */
    public String acquireLock(String lockName, Integer expireSeconds) {
        String lockKey = lockPrefix + lockName;
        String lockValue = UUID.randomUUID().toString();

        if (expireSeconds == null) {
            expireSeconds = lockTimeout;
        }

        try {
            Long result = stringRedisTemplate.execute(distributedLockScript,
                    Collections.singletonList(lockKey),
                    lockValue,
                    String.valueOf(expireSeconds)); // 确保转换为字符串

            if (result != null && result == 1L) {
                log.debug("获取分布式锁成功: lockName={}, lockValue={}, expireSeconds={}",
                        lockName, lockValue, expireSeconds);
                return lockValue;
            } else {
                log.debug("获取分布式锁失败: lockName={}, expireSeconds={}", lockName, expireSeconds);
                return null;
            }
        } catch (Exception e) {
            log.error("获取分布式锁异常: lockName={}, expireSeconds={}", lockName, expireSeconds, e);
            return null;
        }
    }

    /**
     * 释放分布式锁
     * @param lockName 锁名称
     * @param lockValue 锁值
     * @return true-释放成功，false-释放失败
     */
    public boolean releaseLock(String lockName, String lockValue) {
        String lockKey = lockPrefix + lockName;
        try {
            Long result = stringRedisTemplate.execute(releaseLockScript,
                    Collections.singletonList(lockKey),
                    lockValue);

            boolean success = result != null && result == 1L;
            log.debug("释放分布式锁结果: lockName={}, lockValue={}, success={}",
                    lockName, lockValue, success);
            return success;
        } catch (Exception e) {
            log.error("释放分布式锁异常: lockName={}, lockValue={}", lockName, lockValue, e);
            return false;
        }
    }

    /**
     * 初始化产品库存到Redis
     * @param productId 产品ID
     * @param stock 库存数量
     */
    public void initStock(Long productId, Integer stock) {
        String stockKey = stockPrefix + productId;
        try {
            stringRedisTemplate.opsForValue().set(stockKey, String.valueOf(stock));
            log.info("初始化产品库存: productId={}, stock={}", productId, stock);
        } catch (Exception e) {
            log.error("初始化产品库存失败: productId={}, stock={}", productId, stock, e);
        }
    }

    /**
     * 获取产品库存
     * @param productId 产品ID
     * @return 库存数量
     */
    public Integer getStock(Long productId) {
        String stockKey = stockPrefix + productId;
        try {
            Object stock = stringRedisTemplate.opsForValue().get(stockKey);
            return stock != null ? Integer.valueOf(stock.toString()) : 0;
        } catch (Exception e) {
            log.error("获取产品库存失败: productId={}", productId, e);
            return 0;
        }
    }

    /**
     * 设置缓存
     * @param key 键
     * @param value 值
     * @param timeout 过期时间
     * @param unit 时间单位
     */
    public void set(String key, Object value, long timeout, TimeUnit unit) {
        try {
            stringRedisTemplate.opsForValue().set(key, (String) value, timeout, unit);
        } catch (Exception e) {
            log.error("设置缓存失败: key={}, value={}", key, value, e);
        }
    }

    /**
     * 获取缓存
     * @param key 键
     * @return 值
     */
    public Object get(String key) {
        try {
            return stringRedisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.error("获取缓存失败: key={}", key, e);
            return null;
        }
    }

    /**
     * 删除缓存
     * @param key 键
     * @return 是否删除成功
     */
    public boolean delete(String key) {
        try {
            return Boolean.TRUE.equals(stringRedisTemplate.delete(key));
        } catch (Exception e) {
            log.error("删除缓存失败: key={}", key, e);
            return false;
        }
    }

    /**
     * 执行统一抽奖lua脚本（检查+扣减模式）
     * @param userId 用户ID
     * @param activityId 活动ID
     * @param maxDrawCount 最大抽奖次数
     * @param productId 产品ID（中奖产品，可能为null）
     * @param requestId 请求ID
     * @param lockValue 锁值
     * @return 执行结果
     */
    public LotteryLuaResult executeCompleteDrawScript(Long userId, Long activityId, Integer maxDrawCount,
                                                     Long productId, String requestId, String lockValue) {
        return executeCompleteDrawScript(userId, activityId, maxDrawCount, productId, requestId, lockValue, 1);
    }

    /**
     * 执行统一抽奖lua脚本（仅检查模式）
     * @param userId 用户ID
     * @param activityId 活动ID
     * @param maxDrawCount 最大抽奖次数
     * @param requestId 请求ID
     * @param lockValue 锁值
     * @return 执行结果
     */
    public LotteryLuaResult executeCheckOnlyScript(Long userId, Long activityId, Integer maxDrawCount,
                                                  String requestId, String lockValue) {
        return executeCompleteDrawScript(userId, activityId, maxDrawCount, null, requestId, lockValue, 2);
    }

    /**
     * 执行统一抽奖lua脚本（库存回滚模式）
     * @param userId 用户ID
     * @param activityId 活动ID
     * @param productId 产品ID
     * @param requestId 请求ID
     * @param lockValue 锁值
     * @return 执行结果
     */
    public LotteryLuaResult executeStockRollbackScript(Long userId, Long activityId, Long productId,
                                                      String requestId, String lockValue) {
        return executeCompleteDrawScript(userId, activityId, 0, productId, requestId, lockValue, 3);
    }

    /**
     * 执行统一抽奖lua脚本
     * @param userId 用户ID
     * @param activityId 活动ID
     * @param maxDrawCount 最大抽奖次数
     * @param productId 产品ID（可能为null）
     * @param requestId 请求ID
     * @param lockValue 锁值
     * @param operationType 操作类型（1-检查+扣减，2-仅检查，3-回滚库存）
     * @return 执行结果
     */
    private LotteryLuaResult executeCompleteDrawScript(Long userId, Long activityId, Integer maxDrawCount,
                                                      Long productId, String requestId, String lockValue,
                                                      Integer operationType) {
        try {
            // 构建keys
            String limitKey = userLimitPrefix + userId + ":" + activityId;
            String stockKey = productId != null ? stockPrefix + productId : "";
            String lockKey = lockPrefix + "lottery_user_" + userId + "_" + activityId;

            // 构建args - 确保所有参数都是字符串
            String[] args = {
                String.valueOf(maxDrawCount),
                String.valueOf(userId),
                String.valueOf(activityId),
                productId != null ? String.valueOf(productId) : "",
                "1", // 扣减数量
                requestId != null ? requestId : "",
                lockValue != null ? lockValue : "",
                String.valueOf(operationType)
            };

            log.debug("执行统一抽奖lua脚本: userId={}, activityId={}, productId={}, operationType={}",
                    userId, activityId, productId, operationType);

            // 执行lua脚本 - 直接传递字符串数组
            String resultJson = stringRedisTemplate.execute(lotteryDrawCompleteScript,
                    Arrays.asList(limitKey, stockKey, lockKey),
                    args);

            // 解析结果
            LotteryLuaResult result = objectMapper.readValue(resultJson, LotteryLuaResult.class);

            log.info("统一抽奖lua脚本执行完成: userId={}, activityId={}, code={}, message={}",
                    userId, activityId, result.getCode(), result.getMessage());

            return result;

        } catch (Exception e) {
            log.error("执行统一抽奖lua脚本异常: userId={}, activityId={}, productId={}, operationType={}",
                    userId, activityId, productId, operationType, e);

            // 返回异常结果
            LotteryLuaResult errorResult = new LotteryLuaResult();
            errorResult.setCode(-1);
            errorResult.setMessage("脚本执行异常: " + e.getMessage());
            errorResult.setData(new LotteryLuaResult.LotteryLuaData());
            return errorResult;
        }
    }
}