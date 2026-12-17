-- 原子取回被撤销的身份。已过期或重复登出时，不产生新的登出事件。
local session = redis.call('HGET', KEYS[1], ARGV[1])
if session then
    redis.call('HDEL', KEYS[1], ARGV[1])
end
return session
