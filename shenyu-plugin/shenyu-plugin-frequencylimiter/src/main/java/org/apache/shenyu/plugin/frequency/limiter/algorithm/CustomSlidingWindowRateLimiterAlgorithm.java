/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.shenyu.plugin.frequency.limiter.algorithm;

import org.apache.shenyu.common.utils.UUIDUtils;
import org.apache.shenyu.spi.Join;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.Arrays;
import java.util.List;

/**
 * The type Sliding window rate limiter algorithm.
 * @since 2022/11/23 10:51
 */
@Join
public class CustomSlidingWindowRateLimiterAlgorithm {

    private final String scriptName;

    private final RedisScript script;

    public CustomSlidingWindowRateLimiterAlgorithm() {
        RedisScript redisScript = new DefaultRedisScript(this.buildLuaScript(), List.class);
        this.script = redisScript;
        this.scriptName = "custom_sliding_window_request_rate_limiter.lua";
    }

    protected String getKeyName() {
        return "custom_sliding_window_request_rate_limiter";
    }

    public List<String> getKeys(final String id) {
        String prefix = getKeyName() + ".{" + id;
        String tokenKey = prefix + "}.tokens";
        String timestampKey = UUIDUtils.getInstance().generateShortUuid();
        return Arrays.asList(tokenKey, timestampKey);
    }

    public String getScriptName() {
        return scriptName;
    }

    public RedisScript getScript() {
        return script;
    }

    private String buildLuaScript() {
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("local tokens_key = KEYS[1];")
                .append("local timestamp_key = KEYS[2];")
                .append("local capacity = tonumber(ARGV[1]);")
                .append("local now = tonumber(ARGV[2]);")
                .append("local window_size = tonumber(ARGV[3]);")
                .append("local window_time = 1;")
                .append("local last_requested = 0;")
                .append("local exists_key = redis.call('exists', tokens_key);")
                .append("if (exists_key == 1) then ")
                .append("last_requested = redis.call('zcard', tokens_key);")
                .append("end; ")
                .append("local remain_request = capacity - last_requested;")
                .append("local allowed_num = 0;")
                .append("if (last_requested < capacity) then ")
                .append("allowed_num = 1;")
                .append("redis.call('zadd', tokens_key, now, timestamp_key);")
                .append("end;")
                .append("redis.call('zremrangebyscore', tokens_key, 0, now - window_size / window_time);")
                .append("redis.call('expire', tokens_key, window_size);")
                .append("return { allowed_num, remain_request };");

        return stringBuilder.toString();
    }

}
