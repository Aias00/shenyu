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

package org.apache.shenyu.plugin.cache.memory;

import com.google.common.base.Ticker;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SuppressWarnings("unchecked")
public final class MemoryCacheHotPathTest {
    @Test
    void readsAndExistenceChecksStayOnTheSubscriberThread() {
        MemoryCache cache = new MemoryCache();
        byte[] value = "body".getBytes(StandardCharsets.UTF_8);
        cache.cacheData("key", value, 10).block(Duration.ofSeconds(2));
        Thread caller = Thread.currentThread();
        AtomicReference<Thread> observed = new AtomicReference<>();
        assertSame(value, cache.getData("key").doOnNext(ignored -> observed.set(Thread.currentThread())).block(Duration.ofSeconds(2)));
        assertSame(caller, observed.get());
        assertTrue(cache.isExist("key").doOnNext(ignored -> observed.set(Thread.currentThread())).block(Duration.ofSeconds(2)));
        assertSame(caller, observed.get());
        assertNull(cache.getData("missing").block(Duration.ofSeconds(2)));
        assertFalse(cache.isExist("missing").block(Duration.ofSeconds(2)));
    }

    @Test
    void hitNeedsOnlyOneOuterLookupAndOneValueLookup() {
        MemoryCache cache = new MemoryCache();
        byte[] value = new byte[]{1, 2};
        Cache<String, byte[]> entry = spy(CacheBuilder.newBuilder().<String, byte[]>build());
        entry.put("key", value);
        Map<String, Cache<String, byte[]>> entries = spy(new ConcurrentHashMap<>());
        entries.put("key", entry);
        ReflectionTestUtils.setField(cache, "mainCache", entries);
        clearInvocations(entries, entry);
        assertSame(value, cache.getData("key").block(Duration.ofSeconds(2)));
        verify(entries, times(1)).get("key");
        verify(entry, times(1)).getIfPresent("key");
    }

    @Test
    void expirationAndClosingBeforeSubscriptionReturnAnEmptyResult() {
        MemoryCache cache = new MemoryCache();
        AtomicLong nanos = new AtomicLong();
        Ticker ticker = new Ticker() {
            @Override
            public long read() {
                return nanos.get();
            }
        };
        Cache<String, byte[]> entry = CacheBuilder.newBuilder().ticker(ticker).expireAfterWrite(5, TimeUnit.SECONDS).build();
        entry.put("key", new byte[]{1});
        entries(cache).put("key", entry);
        Mono<byte[]> pending = cache.getData("key");
        nanos.set(TimeUnit.SECONDS.toNanos(6));
        assertNull(pending.block(Duration.ofSeconds(2)));
        assertFalse(cache.isExist("key").block(Duration.ofSeconds(2)));
        cache.cacheData("key", new byte[]{2}, 10).block();
        Mono<byte[]> pendingClose = cache.getData("key");
        cache.close();
        assertNull(pendingClose.block(Duration.ofSeconds(2)));
    }

    @Test
    void expiredEntryCleanupCannotDeleteAConcurrentReplacement() {
        MemoryCache cache = new MemoryCache();
        Map<String, Cache<String, byte[]>> entries = entries(cache);
        Cache<String, byte[]> expired = mock(Cache.class);
        Cache<String, byte[]> fresh = CacheBuilder.newBuilder().build();
        byte[] value = new byte[]{9};
        fresh.put("key", value);
        when(expired.getIfPresent("key")).thenAnswer(ignored -> {
            entries.put("key", fresh);
            return null;
        });
        when(expired.asMap()).thenAnswer(ignored -> {
            entries.put("key", fresh);
            return new ConcurrentHashMap<String, byte[]>();
        });
        entries.put("key", expired);
        assertNull(cache.getData("key").block(Duration.ofSeconds(2)));
        assertSame(value, cache.getData("key").block(Duration.ofSeconds(2)));
    }

    private Map<String, Cache<String, byte[]>> entries(final MemoryCache cache) {
        return (Map<String, Cache<String, byte[]>>) ReflectionTestUtils.getField(cache, "mainCache");
    }
}
