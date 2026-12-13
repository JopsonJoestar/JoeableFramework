-- KEYS[1] 为账号 Hash，ARGV 依次为凭证字段、JSON 数据和有效秒数。
if redis.call('HSETNX', KEYS[1], ARGV[1], ARGV[2]) == 0 then
    return 0
end

local expiry = redis.pcall('HEXPIRE', KEYS[1], ARGV[3], 'FIELDS', 1, ARGV[1])
if expiry[1] == 1 then
    return 1
end

-- 过期时间设置失败时，清除刚写入的字段，避免留下永久凭证。
redis.call('HDEL', KEYS[1], ARGV[1])
return redis.error_reply('Could not set login credential expiry')
