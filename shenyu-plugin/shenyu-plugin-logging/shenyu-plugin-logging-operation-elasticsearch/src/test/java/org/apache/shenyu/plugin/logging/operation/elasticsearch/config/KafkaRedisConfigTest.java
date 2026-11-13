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

package org.apache.shenyu.plugin.logging.operation.elasticsearch.config;

import org.apache.shenyu.common.utils.GsonUtils;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.config.OperationKafkaLogCollectConfig.KafkaLogConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Operation Kafka Redis configuration equality tests.
 */
class KafkaRedisConfigTest {

    @Test
    void deserializedEquivalentConfigurationsAreEqual() {
        KafkaLogConfig first = new KafkaLogConfig();
        KafkaLogConfig second = GsonUtils.getInstance().fromJson("{}", KafkaLogConfig.class);
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertEquals(first, first);
        assertNotEquals(first, null);
        assertNotEquals(first, new Object());
    }

    @Test
    void everyRedisConfigurationFieldParticipatesInEquality() {
        KafkaLogConfig original = new KafkaLogConfig();
        String[] changes = {
            "{\"database\":1}", "{\"master\":\"primary\"}", "{\"mode\":\"cluster\"}",
            "{\"url\":\"localhost:6379\"}", "{\"redisPassword\":\"secret\"}",
            "{\"maxIdle\":9}", "{\"minIdle\":1}", "{\"maxActive\":9}", "{\"maxWait\":1000}",
            "{\"securityProtocol\":\"SASL_SSL\"}", "{\"saslMechanism\":\"PLAIN\"}",
            "{\"userName\":\"user\"}", "{\"passWord\":\"secret\"}",
        };
        for (String change : changes) {
            assertNotEquals(original, GsonUtils.getInstance().fromJson(change, KafkaLogConfig.class));
        }
    }
}
