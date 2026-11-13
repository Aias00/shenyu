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

package org.apache.shenyu.plugin.auth.config;

import org.apache.shenyu.common.enums.RedisModeEnum;

import java.io.Serializable;
import java.util.Objects;

/**
 * The type token plugin config.
 */
public class TokenPluginConfig implements Serializable {

    /**
     * token name.
     */
    private String tokenName = "dgcc_authorization";

    /**
     * token cache key prefix.
     */
    private String tokenCacheKeyPrefix;

    /**
     * info key name.
     */
    private String infoKeyName;

    /**
     * redis properties.
     */
    private Integer database = 0;

    private String master;

    private String mode = RedisModeEnum.STANDALONE.getName();

    /**
     * If it is cluster or sentinel mode, separated with `;`.
     */
    private String url;

    /**
     * the password.
     */
    private String password;

    /**
     * Maximum number of "idle" connections in the pool. Use a negative value to
     * indicate an unlimited number of idle connections.
     */
    private int maxIdle = 8;

    /**
     * Target for the minimum number of idle connections to maintain in the pool. This
     * setting only has an effect if it is positive.
     */
    private int minIdle;

    /**
     * Maximum number of connections that can be allocated by the pool at a given
     * time. Use a negative value for no limit.
     */
    private int maxActive = 8;


    /**
     * Gets database.
     *
     * @return the database
     */
    public Integer getDatabase() {
        return database;
    }

    /**
     * Sets database.
     *
     * @param database the database
     */
    public void setDatabase(final Integer database) {
        this.database = database;
    }

    /**
     * Gets master.
     *
     * @return the master
     */
    public String getMaster() {
        return master;
    }

    /**
     * Sets master.
     *
     * @param master the master
     */
    public void setMaster(final String master) {
        this.master = master;
    }

    /**
     * Gets mode.
     *
     * @return the mode
     */
    public String getMode() {
        return mode;
    }

    /**
     * Sets mode.
     *
     * @param mode the mode
     */
    public void setMode(final String mode) {
        this.mode = mode;
    }

    /**
     * Gets url.
     *
     * @return the url
     */
    public String getUrl() {
        return url;
    }

    /**
     * Sets url.
     *
     * @param url the url
     */
    public void setUrl(final String url) {
        this.url = url;
    }

    /**
     * Gets password.
     *
     * @return the password
     */
    public String getPassword() {
        return password;
    }

    /**
     * Sets password.
     *
     * @param password the password
     */
    public void setPassword(final String password) {
        this.password = password;
    }

    /**
     * Gets max idle.
     *
     * @return the max idle
     */
    public int getMaxIdle() {
        return maxIdle;
    }

    /**
     * Sets max idle.
     *
     * @param maxIdle the max idle
     */
    public void setMaxIdle(final int maxIdle) {
        this.maxIdle = maxIdle;
    }

    /**
     * Gets min idle.
     *
     * @return the min idle
     */
    public int getMinIdle() {
        return minIdle;
    }

    /**
     * Sets min idle.
     *
     * @param minIdle the min idle
     */
    public void setMinIdle(final int minIdle) {
        this.minIdle = minIdle;
    }

    /**
     * Gets max active.
     *
     * @return the max active
     */
    public int getMaxActive() {
        return maxActive;
    }

    /**
     * Sets max active.
     *
     * @param maxActive the max active
     */
    public void setMaxActive(final int maxActive) {
        this.maxActive = maxActive;
    }

    /**
     * get token name.
     *
     * @return token name
     */
    public String getTokenName() {
        return tokenName;
    }

    /**
     * set token name.
     *
     * @param tokenName token name
     */
    public void setTokenName(final String tokenName) {
        this.tokenName = tokenName;
    }

    /**
     * get token cache key prefix.
     *
     * @return token cache key prefix
     */
    public String getTokenCacheKeyPrefix() {
        return tokenCacheKeyPrefix;
    }

    /**
     * set token cache key prefix.
     *
     * @param tokenCacheKeyPrefix token cache key prefix
     */
    public void setTokenCacheKeyPrefix(final String tokenCacheKeyPrefix) {
        this.tokenCacheKeyPrefix = tokenCacheKeyPrefix;
    }

    /**
     * get info key name.
     *
     * @return info key name
     */
    public String getInfoKeyName() {
        return infoKeyName;
    }

    /**
     * set info key name.
     *
     * @param infoKeyName info key name
     */
    public void setInfoKeyName(final String infoKeyName) {
        this.infoKeyName = infoKeyName;
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        TokenPluginConfig other = (TokenPluginConfig) obj;
        return Objects.equals(tokenName, other.tokenName) && Objects.equals(tokenCacheKeyPrefix, other.tokenCacheKeyPrefix)
                && Objects.equals(infoKeyName, other.infoKeyName) && Objects.equals(database, other.database)
                && Objects.equals(master, other.master) && Objects.equals(mode, other.mode)
                && Objects.equals(url, other.url) && Objects.equals(password, other.password)
                && maxIdle == other.maxIdle && minIdle == other.minIdle
                && maxActive == other.maxActive;
    }

    @Override
    public int hashCode() {
        return Objects.hash(tokenName, tokenCacheKeyPrefix, infoKeyName, database, master, mode, url, password, maxIdle, minIdle, maxActive);
    }

}
