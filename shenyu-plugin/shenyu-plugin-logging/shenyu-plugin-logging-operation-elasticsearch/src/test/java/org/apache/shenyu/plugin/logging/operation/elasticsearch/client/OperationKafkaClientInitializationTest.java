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

package org.apache.shenyu.plugin.logging.operation.elasticsearch.client;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.KafkaException;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.ShenyuKafkaRequestLog;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.config.OperationKafkaLogCollectConfig.KafkaLogConfig;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The upstream initialization contract must reflect producer readiness and ownership.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
class OperationKafkaClientInitializationTest {

    @Test
    void missingConfigurationDoesNotCreateOrStartAProducer() throws Exception {
        KafkaLogCollectClient client = spy(new KafkaLogCollectClient());
        try (MockedConstruction<KafkaProducer> producers = mockConstruction(KafkaProducer.class)) {
            client.initClient(new KafkaLogConfig());
            client.consume(List.of(new ShenyuKafkaRequestLog()));
            assertEquals(0, producers.constructed().size());
            verify(client, never()).consume0(anyList());
        } finally {
            client.close();
        }
    }

    @Test
    void successfulInitializationChecksMetadataAndClosesTheProducer() {
        KafkaLogCollectClient client = new KafkaLogCollectClient();
        try (MockedConstruction<KafkaProducer> producers = mockConstruction(KafkaProducer.class)) {
            try {
                client.initClient(config());
                assertEquals(1, producers.constructed().size());
                KafkaProducer producer = producers.constructed().get(0);
                verify(producer).partitionsFor("operations");
                verify(producer, never()).send(any(ProducerRecord.class));
                client.close();
                verify(producer).close();
            } finally {
                client.close();
            }
        }
    }

    @Test
    void failedMetadataCheckReleasesTheProducerAndDoesNotStartConsumption() throws Exception {
        KafkaLogCollectClient client = spy(new KafkaLogCollectClient());
        try (MockedConstruction<KafkaProducer> producers = mockConstruction(KafkaProducer.class,
                (producer, context) -> when(producer.partitionsFor("operations")).thenThrow(new KafkaException("metadata unavailable")))) {
            client.initClient(config());
            client.consume(List.of(new ShenyuKafkaRequestLog()));
            client.close();
            verify(producers.constructed().get(0), times(1)).close();
            verify(client, never()).consume0(anyList());
        } finally {
            client.close();
        }
    }

    private KafkaLogConfig config() {
        KafkaLogConfig config = new KafkaLogConfig();
        config.setNamesrvAddr("localhost:9092");
        config.setTopic("operations");
        return config;
    }
}
