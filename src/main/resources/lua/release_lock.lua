-- 释放分布式锁Lua脚本
-- KEYS[1]: 锁key (lottery:lock:lockName)
-- ARGV[1]: 锁值（用于验证锁的所有者）
-- 返回值：1-释放成功，0-释放失败（锁不存在或不是当前持有者）

local lockKey = KEYS[1]
local lockValue = ARGV[1]

-- 获取当前锁的值
local currentValue = redis.call('GET', lockKey)

-- 检查锁是否存在且是当前持有者
if currentValue == lockValue then
    -- 删除锁
    redis.call('DEL', lockKey)
    return 1
else
    -- 锁不存在或不是当前持有者
    return 0
end