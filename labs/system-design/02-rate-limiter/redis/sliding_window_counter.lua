-- Sliding window counter (NOT VERIFIED against a real Redis; see README.md).
-- KEYS[1] = key prefix, e.g. "rl:user:42"; the script touches KEYS[1]..":<windowIndex>"
--           (Redis Cluster note: all keys a script touches should share a hash tag,
--            e.g. use "{user:42}" as the prefix.)
-- ARGV[1] = limit per window
-- ARGV[2] = window_ms
-- ARGV[3] = now_ms
-- Returns: {allowed (1/0), estimated_count_before_this_request}
local limit  = tonumber(ARGV[1])
local window = tonumber(ARGV[2])
local now    = tonumber(ARGV[3])

local idx      = math.floor(now / window)
local curKey   = KEYS[1] .. ':' .. idx
local prevKey  = KEYS[1] .. ':' .. (idx - 1)

local cur  = tonumber(redis.call('GET', curKey)  or '0')
local prev = tonumber(redis.call('GET', prevKey) or '0')

local frac = (now % window) / window
local estimate = prev * (1 - frac) + cur

if estimate + 1 <= limit then
  redis.call('INCR', curKey)
  redis.call('PEXPIRE', curKey, window * 2)   -- must outlive the next window, where it becomes "prev"
  return { 1, math.floor(estimate) }
end
return { 0, math.floor(estimate) }
