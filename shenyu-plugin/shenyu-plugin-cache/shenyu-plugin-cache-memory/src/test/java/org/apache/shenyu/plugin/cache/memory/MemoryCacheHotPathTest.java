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

import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cache reads retain subscription-time behavior with the upstream Caffeine cache.
 */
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
        cache.close();
    }

    @Test
    void pendingReadObservesTheLatestValueAtSubscription() {
        MemoryCache cache = new MemoryCache();
        cache.cacheData("key", new byte[]{1}, 10).block();
        Mono<byte[]> pending = cache.getData("key");
        byte[] replacement = new byte[]{2};
        cache.cacheData("key", replacement, 10).block();
        assertSame(replacement, pending.block(Duration.ofSeconds(2)));
        cache.close();
    }

    @Test
    void expirationAndClosingBeforeSubscriptionReturnAnEmptyResult() {
        MemoryCache cache = new MemoryCache();
        cache.cacheData("key", new byte[]{1}, 10).block();
        Mono<byte[]> pending = cache.getData("key");
        cache.cacheData("key", new byte[]{1}, 0).block();
        assertNull(pending.block(Duration.ofSeconds(2)));
        assertFalse(cache.isExist("key").block(Duration.ofSeconds(2)));
        cache.cacheData("key", new byte[]{2}, 10).block();
        Mono<byte[]> pendingClose = cache.getData("key");
        cache.close();
        assertNull(pendingClose.block(Duration.ofSeconds(2)));
    }

    @Test
    void replacingAnExpiredEntryKeepsTheNewValue() {
        MemoryCache cache = new MemoryCache();
        cache.cacheData("key", new byte[]{1}, 0).block();
        assertNull(cache.getData("key").block(Duration.ofSeconds(2)));
        byte[] replacement = new byte[]{9};
        cache.cacheData("key", replacement, 10).block();
        assertSame(replacement, cache.getData("key").block(Duration.ofSeconds(2)));
        assertTrue(cache.isExist("key").block(Duration.ofSeconds(2)));
        cache.close();
    }
}
