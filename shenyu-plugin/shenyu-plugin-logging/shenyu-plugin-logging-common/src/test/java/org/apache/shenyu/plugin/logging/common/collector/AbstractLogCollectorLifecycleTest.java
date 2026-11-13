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

package org.apache.shenyu.plugin.logging.common.collector;

import org.apache.shenyu.common.concurrent.ShenyuThreadPoolExecutor;
import org.apache.shenyu.plugin.logging.common.client.AbstractLogConsumeClient;
import org.apache.shenyu.plugin.logging.common.config.GenericGlobalConfig;
import org.apache.shenyu.plugin.logging.common.entity.ShenyuRequestLog;
import org.apache.shenyu.plugin.logging.desensitize.api.matcher.KeyWordMatch;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.springframework.test.util.ReflectionTestUtils;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;

/**
 * Collector lifecycle must not duplicate consumers or discard queued logs on refresh.
 */
class AbstractLogCollectorLifecycleTest {

    @Test
    void repeatedStartPreservesPendingLogsAndUpdatesCapacity() throws Exception {
        TestCollector collector = new TestCollector();
        try (MockedConstruction<ShenyuThreadPoolExecutor> pools = mockConstruction(ShenyuThreadPoolExecutor.class)) {
            try {
                collector.start();
                ShenyuRequestLog first = new ShenyuRequestLog();
                final ShenyuRequestLog second = new ShenyuRequestLog();
                collector.collect(first);
                collector.config.setBufferQueueSize(2);
                collector.start();
                collector.collect(second);
                assertEquals(List.of(first, second), new ArrayList<>(queue(collector)));
                collector.collect(new ShenyuRequestLog());
                assertEquals(2, queue(collector).size());
                collector.config.setBufferQueueSize(1);
                collector.start();
                assertEquals(List.of(first, second), new ArrayList<>(queue(collector)));
                assertEquals(1, pools.constructed().size());
            } finally {
                collector.close();
                for (ShenyuThreadPoolExecutor pool : pools.constructed()) {
                    verify(pool).shutdown();
                }
            }
        }
    }

    @Test
    void closeAndRestartTerminateOldWorkerAndContinueDelivery() throws Exception {
        TestCollector collector = new TestCollector();
        List<ShenyuRequestLog> delivered = new CopyOnWriteArrayList<>();
        doAnswer(call -> {
            List<ShenyuRequestLog> batch = call.getArgument(0);
            delivered.addAll(batch);
            return null;
        }).when(collector.client).consume(anyList());
        List<ThreadPoolExecutor> pools = new ArrayList<>();
        try {
            for (int index = 0; index < 3; index++) {
                collector.start();
                ThreadPoolExecutor pool = (ThreadPoolExecutor) ReflectionTestUtils.getField(collector, "threadExecutor");
                pools.add(pool);
                ShenyuRequestLog marker = new ShenyuRequestLog();
                marker.setPath("/log/" + index);
                collector.collect(marker);
                await().atMost(2, TimeUnit.SECONDS).until(() -> delivered.contains(marker));
                collector.close();
                assertTrue(pool.isShutdown());
                assertTrue(pool.awaitTermination(2, TimeUnit.SECONDS));
            }
            assertEquals(List.of("/log/0", "/log/1", "/log/2"), delivered.stream().map(ShenyuRequestLog::getPath).collect(Collectors.toList()));
            collector.close();
        } finally {
            collector.close();
            for (ThreadPoolExecutor pool : pools) {
                if (pool != null) {
                    pool.shutdownNow();
                }
            }
        }
    }

    @Test
    void immediateRestartCannotRevivePreviousConsumer() throws Exception {
        TestCollector collector = new TestCollector();
        CountDownLatch inFlight = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicBoolean firstBatch = new AtomicBoolean(true);
        doAnswer(call -> {
            List<ShenyuRequestLog> batch = call.getArgument(0);
            if (!batch.isEmpty() && firstBatch.compareAndSet(true, false)) {
                inFlight.countDown();
                assertTrue(release.await(2, TimeUnit.SECONDS));
            }
            return null;
        }).when(collector.client).consume(anyList());
        ThreadPoolExecutor previous = null;
        try {
            collector.start();
            previous = (ThreadPoolExecutor) ReflectionTestUtils.getField(collector, "threadExecutor");
            collector.collect(new ShenyuRequestLog());
            assertTrue(inFlight.await(2, TimeUnit.SECONDS));
            collector.close();
            collector.start();
            release.countDown();
            assertTrue(previous.awaitTermination(2, TimeUnit.SECONDS));
            ThreadPoolExecutor current = (ThreadPoolExecutor) ReflectionTestUtils.getField(collector, "threadExecutor");
            assertTrue(!current.isShutdown());
        } finally {
            release.countDown();
            collector.close();
            if (previous != null) {
                previous.shutdownNow();
            }
        }
    }

    @Test
    void slowClientCloseDoesNotBlockRequestLogging() throws Exception {
        TestCollector collector = new TestCollector();
        CountDownLatch closing = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        doAnswer(call -> {
            closing.countDown();
            assertTrue(release.await(2, TimeUnit.SECONDS));
            return null;
        }).when(collector.client).close();
        Thread closer = new Thread(() -> {
            try {
                collector.close();
            } catch (Exception ex) {
                throw new IllegalStateException(ex);
            }
        }, "log-collector-close-test");
        closer.setDaemon(true);
        collector.start();
        try {
            closer.start();
            assertTrue(closing.await(1, TimeUnit.SECONDS));
            assertTimeoutPreemptively(Duration.ofMillis(200), () -> collector.collect(new ShenyuRequestLog()));
        } finally {
            release.countDown();
            closer.join(2000);
            collector.close();
        }
    }

    @SuppressWarnings("unchecked")
    private BlockingQueue<ShenyuRequestLog> queue(final TestCollector collector) {
        return (BlockingQueue<ShenyuRequestLog>) ReflectionTestUtils.getField(collector, "bufferQueue");
    }

    private static final class TestCollector extends AbstractLogCollector<AbstractLogConsumeClient<GenericGlobalConfig, ShenyuRequestLog>, ShenyuRequestLog, GenericGlobalConfig> {

        private final GenericGlobalConfig config = new GenericGlobalConfig();

        @SuppressWarnings("unchecked")
        private final AbstractLogConsumeClient<GenericGlobalConfig, ShenyuRequestLog> client = mock(AbstractLogConsumeClient.class);

        private TestCollector() {
            config.setBufferQueueSize(1);
        }

        @Override
        protected AbstractLogConsumeClient<GenericGlobalConfig, ShenyuRequestLog> getLogConsumeClient() {
            return client;
        }

        @Override
        protected GenericGlobalConfig getLogCollectConfig() {
            return config;
        }

        @Override
        protected void desensitizeLog(final ShenyuRequestLog log, final KeyWordMatch matcher, final String algorithm) {
        }
    }
}
