-- 库存扣减Lua脚本
-- KEYS[1]: 库存key (lottery:stock:productId)
-- ARGV[1]: 扣减数量
-- ARGV[2]: 产品ID
-- ARGV[3]: 业务ID（用于日志）
-- 返回值：1-扣减成功，0-库存不足，-1-产品不存在

local stockKey = KEYS[1]
local deductAmount = tonumber(ARGV[1])
local productId = ARGV[2]
local businessId = ARGV[3]

-- 检查库存key是否存在
if redis.call('EXISTS', stockKey) == 0 then
    return -1
end

-- 获取当前库存
local currentStock = tonumber(redis.call('GET', stockKey))
if currentStock == nil then
    return -1
end

-- 检查库存是否充足
if currentStock < deductAmount then
    return 0
end

-- 扣减库存
local newStock = currentStock - deductAmount
redis.call('SET', stockKey, newStock)

-- 记录库存变更日志到Redis（可选，用于调试）
local logKey = 'lottery:stock:log:' .. productId .. ':' .. businessId
local logData = {
    productId = productId,
    businessId = businessId,
    changeType = 1, -- 1-扣减
    changeAmount = deductAmount,
    beforeStock = currentStock,
    afterStock = newStock,
    timestamp = redis.call('TIME')[1]
}

-- 将日志数据序列化为JSON字符串存储
redis.call('HSET', logKey,
    'productId', productId,
    'businessId', businessId,
    'changeType', 1,
    'changeAmount', deductAmount,
    'beforeStock', currentStock,
    'afterStock', newStock,
    'timestamp', redis.call('TIME')[1]
)

-- 设置日志过期时间（7天）
redis.call('EXPIRE', logKey, 604800)

return 1