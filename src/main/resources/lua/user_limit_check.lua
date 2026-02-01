-- 用户抽奖限制检查Lua脚本
-- KEYS[1]: 用户限制key (lottery:user:limit:userId:activityId)
-- ARGV[1]: 最大抽奖次数
-- ARGV[2]: 用户ID
-- ARGV[3]: 活动ID
-- 返回值：1-可以抽奖，0-超过限制

local limitKey = KEYS[1]
local maxDrawCount = tonumber(ARGV[1])
local userId = ARGV[2]
local activityId = ARGV[3]

-- 获取当前抽奖次数
local currentCount = tonumber(redis.call('GET', limitKey))
if currentCount == nil then
    currentCount = 0
end

-- 检查是否超过限制
if currentCount >= maxDrawCount then
    return 0
end

-- 增加抽奖次数
redis.call('INCR', limitKey)

-- 设置过期时间（24小时，可根据业务需求调整）
redis.call('EXPIRE', limitKey, 86400)

return 1