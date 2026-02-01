package com.example.lottery_demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.scripting.support.ResourceScriptSource;

/**
 * Redis配置类
 * 配置RedisTemplate和Lua脚本
 */
@Configuration
public class RedisConfig {

    /**
     * 配置RedisTemplate
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        // 设置key序列化方式
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());

        // 设置value序列化方式
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());

        template.afterPropertiesSet();
        return template;
    }

    /**
     * 库存扣减Lua脚本
     * 返回值：1-扣减成功，0-库存不足，-1-产品不存在
     */
    @Bean
    public DefaultRedisScript<Long> stockDeductScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/stock_deduct.lua")));
        script.setResultType(Long.class);
        return script;
    }

    /**
     * 库存回滚Lua脚本
     * 返回值：1-回滚成功，0-回滚失败
     */
    @Bean
    public DefaultRedisScript<Long> stockRollbackScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/stock_rollback.lua")));
        script.setResultType(Long.class);
        return script;
    }

    /**
     * 用户抽奖限制检查Lua脚本
     * 返回值：1-可以抽奖，0-超过限制
     */
    @Bean
    public DefaultRedisScript<Long> userLimitCheckScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/user_limit_check.lua")));
        script.setResultType(Long.class);
        return script;
    }

    /**
     * 分布式锁Lua脚本
     * 返回值：1-获取锁成功，0-获取锁失败
     */
    @Bean
    public DefaultRedisScript<Long> distributedLockScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/distributed_lock.lua")));
        script.setResultType(Long.class);
        return script;
    }

    /**
     * 释放分布式锁Lua脚本
     * 返回值：1-释放成功，0-释放失败
     */
    @Bean
    public DefaultRedisScript<Long> releaseLockScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/release_lock.lua")));
        script.setResultType(Long.class);
        return script;
    }

    /**
     * 统一抽奖执行Lua脚本
     * 整合用户限制检查、库存扣减、分布式锁等操作
     * 返回值：JSON格式字符串，包含所有操作结果
     */
    @Bean
    public DefaultRedisScript<String> lotteryDrawCompleteScript() {
        DefaultRedisScript<String> script = new DefaultRedisScript<>();
        script.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/lottery_draw_complete.lua")));
        script.setResultType(String.class);
        return script;
    }
}