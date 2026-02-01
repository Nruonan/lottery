-- 统一抽奖执行Lua脚本
-- 整合用户限制检查、库存扣减、分布式锁等操作，减少网络往返
--
-- KEYS[1]: 用户限制key (lottery:user:limit:userId:activityId)
-- KEYS[2]: 库存key (lottery:stock:productId) - 可能为空，表示未中奖
-- KEYS[3]: 分布式锁key (lottery:lock:lockName)
--
-- ARGV[1]: 最大抽奖次数
-- ARGV[2]: 用户ID
-- ARGV[3]: 活动ID
-- ARGV[4]: 产品ID（中奖产品，可能为空）
-- ARGV[5]: 扣减数量（通常为1）
-- ARGV[6]: 业务ID（requestId）
-- ARGV[7]: 锁值（用于释放锁）
-- ARGV[8]: 操作类型（1-检查+扣减，2-仅检查，3-回滚库存）
--
-- 返回值：JSON格式字符串
-- {
--   "code": 1,           // 1-成功，0-失败，-1-异常
--   "message": "success", // 结果消息
--   "data": {
--     "userLimitResult": 1,    // 用户限制检查结果
--     "stockResult": 1,        // 库存操作结果
--     "lockReleased": true,    // 锁释放结果
--     "userDrawCount": 5       // 用户当前抽奖次数
--   }
-- }

local limitKey = KEYS[1]
local stockKey = KEYS[2]
local lockKey = KEYS[3]

local maxDrawCount = tonumber(ARGV[1])
local userId = ARGV[2]
local activityId = ARGV[3]
local productId = ARGV[4]
local deductAmount = tonumber(ARGV[5])
local businessId = ARGV[6]
local lockValue = ARGV[7]
local operationType = tonumber(ARGV[8])

-- 结果对象
local result = {
    code = 1,
    message = "success",
    data = {
        userLimitResult = 0,
        stockResult = 0,
        lockReleased = false,
        userDrawCount = 0
    }
}

-- 辅助函数：返回JSON格式结果
local function returnResult(code, message, data)
    result.code = code
    result.message = message
    if data then
        for k, v in pairs(data) do
            result.data[k] = v
        end
    end

    -- 简单的JSON序列化
    local jsonStr = '{"code":' .. result.code ..
                   ',"message":"' .. result.message ..
                   '","data":{"userLimitResult":' .. result.data.userLimitResult ..
                   ',"stockResult":' .. result.data.stockResult ..
                   ',"lockReleased":' .. (result.data.lockReleased and 'true' or 'false') ..
                   ',"userDrawCount":' .. result.data.userDrawCount .. '}}'
    return jsonStr
end

-- 1. 用户抽奖限制检查
if operationType == 1 or operationType == 2 then
    -- 获取当前抽奖次数
    local currentCount = tonumber(redis.call('GET', limitKey))
    if currentCount == nil then
        currentCount = 0
    end

    result.data.userDrawCount = currentCount

    -- 检查是否超过限制
    if currentCount >= maxDrawCount then
        return returnResult(0, "已达到最大抽奖次数限制", {userLimitResult = 0})
    end

    -- 增加抽奖次数
    redis.call('INCR', limitKey)
    -- 设置过期时间（24小时）
    redis.call('EXPIRE', limitKey, 86400)

    result.data.userLimitResult = 1
    result.data.userDrawCount = currentCount + 1
end

-- 2. 库存操作
if operationType == 1 and stockKey ~= "" and productId ~= "" then
    -- 检查库存key是否存在
    if redis.call('EXISTS', stockKey) == 0 then
        return returnResult(-1, "产品不存在", {stockResult = -1})
    end

    -- 获取当前库存
    local currentStock = tonumber(redis.call('GET', stockKey))
    if currentStock == nil then
        return returnResult(-1, "库存数据异常", {stockResult = -1})
    end

    -- 检查库存是否充足
    if currentStock < deductAmount then
        return returnResult(0, "库存不足", {stockResult = 0})
    end

    -- 扣减库存
    local newStock = currentStock - deductAmount
    redis.call('SET', stockKey, newStock)

    -- 记录库存变更日志
    local logKey = 'lottery:stock:log:' .. productId .. ':' .. businessId
    redis.call('HSET', logKey,
        'productId', productId,
        'businessId', businessId,
        'changeType', 1, -- 1-扣减
        'changeAmount', deductAmount,
        'beforeStock', currentStock,
        'afterStock', newStock,
        'timestamp', redis.call('TIME')[1]
    )
    -- 设置日志过期时间（7天）
    redis.call('EXPIRE', logKey, 604800)

    result.data.stockResult = 1

elseif operationType == 3 and stockKey ~= "" and productId ~= "" then
    -- 库存回滚操作
    if redis.call('EXISTS', stockKey) == 0 then
        return returnResult(-1, "产品不存在", {stockResult = -1})
    end

    -- 增加库存
    local currentStock = tonumber(redis.call('GET', stockKey))
    if currentStock == nil then
        currentStock = 0
    end

    local newStock = currentStock + deductAmount
    redis.call('SET', stockKey, newStock)

    -- 记录库存变更日志
    local logKey = 'lottery:stock:log:' .. productId .. ':' .. businessId .. ':rollback'
    redis.call('HSET', logKey,
        'productId', productId,
        'businessId', businessId,
        'changeType', 2, -- 2-回滚
        'changeAmount', deductAmount,
        'beforeStock', currentStock,
        'afterStock', newStock,
        'timestamp', redis.call('TIME')[1]
    )
    redis.call('EXPIRE', logKey, 604800)

    result.data.stockResult = 1
end

-- 3. 释放分布式锁
if lockKey ~= "" and lockValue ~= "" then
    -- 检查锁值是否匹配
    local currentLockValue = redis.call('GET', lockKey)
    if currentLockValue == lockValue then
        redis.call('DEL', lockKey)
        result.data.lockReleased = true
    else
        result.data.lockReleased = false
    end
end

-- 返回最终结果
return returnResult(result.code, result.message, result.data)