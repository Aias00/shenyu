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

import org.apache.shenyu.plugin.logging.common.config.GenericGlobalConfig;

import java.util.Objects;
import java.util.Optional;

/**
 * log collect config, include elasticsearch config.
 * Host and port must be included, and others are optional.
 * We should operate the configuration through admin instead of the configuration file.
 */
public class OperationElasticSearchLogCollectConfig {

    public static final OperationElasticSearchLogCollectConfig INSTANCE = new OperationElasticSearchLogCollectConfig();

    private OperationElasticSearchLogConfig operationElasticSearchLogConfig;

    /**
     * get elastic search log config.
     *
     * @return log config
     */
    public OperationElasticSearchLogConfig getOperationElasticSearchLogConfig() {
        return Optional.ofNullable(operationElasticSearchLogConfig).orElse(new OperationElasticSearchLogConfig());
    }

    /**
     * set elastic search log config.
     *
     * @param operationElasticSearchLogConfig log config.
     */
    public void setOperationElasticSearchLogConfig(final OperationElasticSearchLogConfig operationElasticSearchLogConfig) {
        this.operationElasticSearchLogConfig = operationElasticSearchLogConfig;
    }

    /**
     * elastic search log config.
     */
    public static class OperationElasticSearchLogConfig extends GenericGlobalConfig {

        private String host;

        private String port;

        private String username;

        private String password;

        private Boolean authCache;

        private String compressAlg;

        private String indexName;
        
        private Integer database;
        
        private String master;
        
        private String mode;
        
        private String url;
        
        private String redisPassword;
        
        private Integer maxIdle;
        
        private Integer minIdle;
        
        private Integer maxActive;
        
        private Integer maxWait;

        /**
         * getIndexName.
         * @return indexName
         */
        public String getIndexName() {
            return indexName;
        }

        /**
         * setIndexName.
         * @param indexName indexName
         */
        public void setIndexName(final String indexName) {
            this.indexName = indexName;
        }

        /**
         * whether compress.
         *
         * @return compress or not
         */
        public String getCompressAlg() {
            return compressAlg;
        }

        /**
         * set compress.
         *
         * @param compressAlg compress alg.
         */
        public void setCompressAlg(final String compressAlg) {
            this.compressAlg = compressAlg;
        }

        /**
         * get host.
         *
         * @return host
         */
        public String getHost() {
            return host;
        }

        /**
         * set host.
         *
         * @param host host name
         */
        public void setHost(final String host) {
            this.host = host;
        }

        /**
         * get port.
         *
         * @return port
         */
        public String getPort() {
            return port;
        }

        /**
         * set port.
         *
         * @param port port name
         */
        public void setPort(final String port) {
            this.port = port;
        }

        /**
         * get userName.
         * @return userName
         */
        public String getUsername() {
            return username;
        }

        /**
         * set userName.
         *
         * @param username userName
         */
        public void setUsername(final String username) {
            this.username = username;
        }

        /**
         * get password.
         * @return password
         */
        public String getPassword() {
            return password;
        }

        /**
         * set password.
         *
         * @param password password
         */
        public void setPassword(final String password) {
            this.password = password;
        }

        /**
         * get authCache.
         * @return authCache
         */
        public Boolean getAuthCache() {
            return authCache;
        }

        /**
         * set authCache.
         *
         * @param authCache authCache
         */
        public void setAuthCache(final Boolean authCache) {
            this.authCache = authCache;
        }
        
        public Integer getDatabase() {
            return database;
        }
        
        public void setDatabase(final Integer database) {
            this.database = database;
        }
        
        public String getMaster() {
            return master;
        }
        
        public void setMaster(final String master) {
            this.master = master;
        }
        
        public String getMode() {
            return mode;
        }
        
        public void setMode(final String mode) {
            this.mode = mode;
        }
        
        public String getUrl() {
            return url;
        }
        
        public void setUrl(final String url) {
            this.url = url;
        }
        
        public String getRedisPassword() {
            return redisPassword;
        }
        
        public void setRedisPassword(final String redisPassword) {
            this.redisPassword = redisPassword;
        }
        
        public Integer getMaxIdle() {
            return maxIdle;
        }
        
        public void setMaxIdle(final Integer maxIdle) {
            this.maxIdle = maxIdle;
        }
        
        public Integer getMinIdle() {
            return minIdle;
        }
        
        public void setMinIdle(final Integer minIdle) {
            this.minIdle = minIdle;
        }
        
        public Integer getMaxActive() {
            return maxActive;
        }
        
        public void setMaxActive(final Integer maxActive) {
            this.maxActive = maxActive;
        }
        
        public Integer getMaxWait() {
            return maxWait;
        }
        
        public void setMaxWait(final Integer maxWait) {
            this.maxWait = maxWait;
        }
        
        @Override
        public boolean equals(final Object o) {
            if (this == o) {
                return Boolean.TRUE;
            }

            if (o == null || getClass() != o.getClass()) {
                return Boolean.FALSE;
            }

            OperationElasticSearchLogConfig that = (OperationElasticSearchLogConfig) o;
            return Objects.equals(getHost(), that.getHost())
                    && Objects.equals(getCompressAlg(), that.getCompressAlg())
                    && Objects.equals(getPort(), that.getPort())
                    && Objects.equals(getSampleRate(), that.getSampleRate())
                    && Objects.equals(getBufferQueueSize(), that.getBufferQueueSize())
                    && Objects.equals(getMaxRequestBody(), that.getMaxRequestBody())
                    && Objects.equals(getMaxResponseBody(), that.getMaxResponseBody())
                    && Objects.equals(getIndexName(), that.getIndexName())
                    && Objects.equals(getUsername(), that.getUsername())
                    && Objects.equals(getPassword(), that.getPassword())
                    && Objects.equals(getAuthCache(), that.getAuthCache())
                    && Objects.equals(getDatabase(), that.getDatabase())
                    && Objects.equals(getMaster(), that.getMaster())
                    && Objects.equals(getMode(), that.getMode())
                    && Objects.equals(getUrl(), that.getUrl())
                    && Objects.equals(getRedisPassword(), that.getRedisPassword())
                    && Objects.equals(getMaxIdle(), that.getMaxIdle())
                    && Objects.equals(getMinIdle(), that.getMinIdle())
                    && Objects.equals(getMaxActive(), that.getMaxActive())
                    && Objects.equals(getMaxWait(), that.getMaxWait());
        }

        @Override
        public int hashCode() {
            return Objects.hash(host, compressAlg, port, getSampleRate(), 
                    getBufferQueueSize(), getMaxRequestBody(), getMaxResponseBody(), 
                    indexName, username, password, authCache, database, master, mode, 
                    url, redisPassword, maxIdle, minIdle, maxActive, maxWait);
        }
    }

    /**
     * api log config.
     */
    public static class LogApiConfig {

        private String index;

        /**
         * 0 means never sample, 1 means always sample. Minimum probability is 0.01, or 1% of logging
         */
        private String sampleRate;

        /**
         * get sample rate.
         *
         * @return sample rate
         */
        public String getSampleRate() {
            return sampleRate;
        }

        /**
         * set sample rate.
         *
         * @param sampleRate sample rate
         */
        public void setSampleRate(final String sampleRate) {
            this.sampleRate = sampleRate;
        }

        /**
         * get index name.
         *
         * @return index name
         */
        public String getIndex() {
            return index;
        }

        /**
         * set index name.
         *
         * @param index index name
         */
        public void setIndex(final String index) {
            this.index = index;
        }

    }

}
