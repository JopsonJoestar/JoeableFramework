-- 同一次执行中检查票据是否仍有效并删除，只有一个确认请求能成功。
if redis.call('HGET', KEYS[1], ARGV[1]) then
    return redis.call('HDEL', KEYS[1], ARGV[1])
end
return 0
