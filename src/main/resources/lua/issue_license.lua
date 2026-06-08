-- KEYS[1] = 当日剩余凭证计数 key
-- KEYS[2] = 当日已分配机器指纹集合 key
-- ARGV[1] = 机器指纹 machineId
-- ARGV[2] = 每日限量 quota
-- ARGV[3] = 过期秒数 ttl
-- 返回: >=0 发放成功(返回剩余数) ; -1 该机器已领取 ; -2 今日已发完
local key = KEYS[1]
local machineSetKey = KEYS[2]
local machineId = ARGV[1]
local quota = tonumber(ARGV[2])
local ttl = tonumber(ARGV[3])

-- 首次访问当日初始化限量
if redis.call('exists', key) == 0 then
    redis.call('set', key, quota)
    redis.call('expire', key, ttl)
end

-- 机器指纹唯一性校验：一机一证
if redis.call('sismember', machineSetKey, machineId) == 1 then
    return -1
end

local remaining = redis.call('decr', key)
if remaining >= 0 then
    redis.call('sadd', machineSetKey, machineId)
    if redis.call('ttl', machineSetKey) < 0 then
        redis.call('expire', machineSetKey, ttl)
    end
    return remaining
else
    redis.call('incr', key)  -- 回滚，防止计数变负
    return -2
end
