-- 分布式锁获取Lua脚本
-- KEYS[1]: 锁key (lottery:lock:lockName)
-- ARGV[1]: 锁值（通常是UUID+线程ID）
-- ARGV[2]: 过期时间（秒）
-- 返回值：1-获取锁成功，0-获取锁失败

local lockKey = KEYS[1]
local lockValue = ARGV[1]
local expireTime = ARGV[2]  -- 直接使用字符串，不转换为数字

-- 尝试获取锁
local result = redis.call('SET', lockKey, lockValue, 'NX', 'EX', expireTime)

if result then
    return 1
else
    return 0
end