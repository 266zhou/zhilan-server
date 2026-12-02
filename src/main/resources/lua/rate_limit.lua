-- 滑动窗口限流脚本（原子执行）
--
-- KEYS[1] = ZSet 的 key,例如 limit:seckill:2001
-- ARGV[1] = 当前时间戳（毫秒）
-- ARGV[2] = 窗口大小（毫秒）
-- ARGV[3] = 窗口内允许的最大请求数
-- ARGV[4] = 本次请求的唯一标识 （member）
--
-- 返回值：
-- 1 = 放行
-- 0 = 拒绝

local key    = KEYS[1]
local now    = tonumber(ARGV[1])
local window = tonumber(ARGV[2])
local limit  = tonumber(ARGV[3])
local member = ARGV[4]

-- ① 删掉窗口外的旧记录（score 范围 0 ~ now-window）
redis.call('zremrangebyscore', key, 0, now - window)

-- ② 统计窗口内还剩多少条
local count = redis.call('zcard', key)

-- ③ 超过阈值 → 拒绝
if count >= limit then
    -- 注意：这里【不要】再写记录，否则被拒绝的请求会占满窗口
    return 0
end

-- ④ 未超限 → 记录本次请求
--    score 用毫秒时间戳，member 必须唯一（同一毫秒多次请求也不能重复）
redis.call('zadd', key, now, member)

-- ⑤ 给 key 设置过期时间，避免长期无人访问的 key 永久占内存
--    窗口有多长，key 就该活多久（再长就没意义了）
redis.call('pexpire', key, window)

return 1



