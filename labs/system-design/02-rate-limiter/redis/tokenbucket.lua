-- Token bucket (NOT VERIFIED against a real Redis; see README.md).
-- KEYS[1] = bucket key
-- ARGV[1] = capacity (max tokens, also the burst size)
-- ARGV[2] = refill_per_sec
-- ARGV[3] = now_ms   (caller-supplied; see README for why TIME is the better source)
-- ARGV[4] = cost     (tokens for this request, normally 1)
-- Returns: {allowed (1/0), tokens_remaining_floor, retry_after_ms}
local cap  = tonumber(ARGV[1])
local rate = tonumber(ARGV[2])
local now  = tonumber(ARGV[3])
local cost = tonumber(ARGV[4])

local b = redis.call('HMGET', KEYS[1], 'tokens', 'ts')
local tokens = tonumber(b[1])
local ts = tonumber(b[2])
if tokens == nil then tokens = cap end
if ts == nil then ts = now end

-- lazy refill; clamp negative elapsed so clock skew between app nodes can not drain the bucket
local elapsed = math.max(0, now - ts)
tokens = math.min(cap, tokens + (elapsed / 1000.0) * rate)

local allowed = 0
local retry_ms = 0
if tokens >= cost then
  tokens = tokens - cost
  allowed = 1
else
  retry_ms = math.ceil(((cost - tokens) / rate) * 1000)
end

redis.call('HSET', KEYS[1], 'tokens', tostring(tokens), 'ts', tostring(math.max(ts, now)))
-- idle buckets expire; after a full refill period the state equals a fresh bucket anyway
redis.call('PEXPIRE', KEYS[1], math.ceil(cap / rate * 1000) * 2)

return { allowed, math.floor(tokens), retry_ms }
