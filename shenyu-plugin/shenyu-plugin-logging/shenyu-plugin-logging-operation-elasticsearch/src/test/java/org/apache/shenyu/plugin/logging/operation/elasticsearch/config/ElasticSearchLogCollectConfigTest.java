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

import org.apache.shenyu.plugin.logging.operation.elasticsearch.config.OperationElasticSearchLogCollectConfig.LogApiConfig;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.config.OperationElasticSearchLogCollectConfig.OperationElasticSearchLogConfig;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * The Test Case For LogCollectConfig.
 */
public final class ElasticSearchLogCollectConfigTest {

    @Test
    public void testSetLogApiConfigSampleRate() {
        OperationElasticSearchLogCollectConfig.LogApiConfig logApiConfig = new OperationElasticSearchLogCollectConfig.LogApiConfig();
        logApiConfig.setSampleRate("1");
        Assertions.assertEquals(logApiConfig.getSampleRate(), "1");
    }

    @Test
    public void testGetGlobalLogConfigSampleRate() {
        OperationElasticSearchLogConfig elasticSearchLogConfig = new OperationElasticSearchLogConfig();
        elasticSearchLogConfig.setSampleRate("1");
        Assertions.assertEquals(elasticSearchLogConfig.getSampleRate(), "1");
    }

    @Test
    public void testSetGlobalLogConfigMaxResponseBody() {
        OperationElasticSearchLogConfig elasticSearchLogConfig = new OperationElasticSearchLogConfig();
        elasticSearchLogConfig.setMaxResponseBody(5);
        Assertions.assertEquals(elasticSearchLogConfig.getMaxResponseBody(), 5);
    }

    @Test
    public void testSetGlobalLogConfigMaxRequestBody() {
        OperationElasticSearchLogConfig elasticSearchLogConfig = new OperationElasticSearchLogConfig();
        elasticSearchLogConfig.setMaxRequestBody(5);
        Assertions.assertEquals(elasticSearchLogConfig.getMaxRequestBody(), 5);
    }

    @Test
    public void testSetGlobalLogConfigHost() {
        OperationElasticSearchLogConfig elasticSearchLogConfig = new OperationElasticSearchLogConfig();
        elasticSearchLogConfig.setHost("localhost");
        Assertions.assertEquals(elasticSearchLogConfig.getHost(), "localhost");
    }

    @Test
    public void testSetGlobalLogConfigPort() {
        OperationElasticSearchLogConfig elasticSearchLogConfig = new OperationElasticSearchLogConfig();
        elasticSearchLogConfig.setPort("9200");
        Assertions.assertEquals(elasticSearchLogConfig.getPort(), "9200");
    }

    @Test
    public void testGetGlobalLogConfig() {
        OperationElasticSearchLogCollectConfig elasticSearchLogCollectConfig = new OperationElasticSearchLogCollectConfig();
        OperationElasticSearchLogConfig elasticSearchLogConfig = new OperationElasticSearchLogConfig();
        elasticSearchLogCollectConfig.setOperationElasticSearchLogConfig(elasticSearchLogConfig);
        Assertions.assertEquals(elasticSearchLogCollectConfig.getOperationElasticSearchLogConfig(), elasticSearchLogConfig);
    }

    @Test
    public void testCompressAlg() {
        OperationElasticSearchLogConfig elasticSearchLogConfig = new OperationElasticSearchLogConfig();
        elasticSearchLogConfig.setCompressAlg("LZ4");
        Assertions.assertEquals(elasticSearchLogConfig.getCompressAlg(), "LZ4");
    }

    @Test
    public void testIndex() {
        OperationElasticSearchLogCollectConfig.LogApiConfig logApiConfig = new LogApiConfig();
        logApiConfig.setIndex("shenyu-access-logging");
        Assertions.assertEquals(logApiConfig.getIndex(), "shenyu-access-logging");
    }
}
