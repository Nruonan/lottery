-- 库存回滚Lua脚本
-- KEYS[1]: 库存key (lottery:stock:productId)
-- ARGV[1]: 回滚数量
-- ARGV[2]: 产品ID
-- ARGV[3]: 业务ID（用于日志）
-- 返回值：1-回滚成功，0-回滚失败

local stockKey = KEYS[1]
local rollbackAmount = tonumber(ARGV[1])
local productId = ARGV[2]
local businessId = ARGV[3]

-- 检查库存key是否存在
if redis.call('EXISTS', stockKey) == 0 then
    return 0
end

-- 获取当前库存
local currentStock = tonumber(redis.call('GET', stockKey))
if currentStock == nil then
    return 0
end

-- 回滚库存
local newStock = currentStock + rollbackAmount
redis.call('SET', stockKey, newStock)

-- 记录库存变更日志到Redis
local logKey = 'lottery:stock:log:' .. productId .. ':' .. businessId .. ':rollback'
redis.call('HSET', logKey,
    'productId', productId,
    'businessId', businessId,
    'changeType', 2, -- 2-回滚
    'changeAmount', rollbackAmount,
    'beforeStock', currentStock,
    'afterStock', newStock,
    'timestamp', redis.call('TIME')[1]
)

-- 设置日志过期时间（7天）
redis.call('EXPIRE', logKey, 604800)

return 1