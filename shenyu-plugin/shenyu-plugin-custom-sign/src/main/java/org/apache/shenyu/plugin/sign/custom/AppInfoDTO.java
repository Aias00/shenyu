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

package org.apache.shenyu.plugin.sign.custom;

import java.io.Serializable;

public class AppInfoDTO implements Serializable {

    /**
     * app key.
     */
    private String appKey;

    /**
     * app secret.
     */
    private String appSecret;

    /**
     * sign type.
     */
    private String signType;

    /**
     * enabled.
     */
    private Integer enabled;

    public String getAppKey() {
        return appKey;
    }

    public void setAppKey(final String appKey) {
        this.appKey = appKey;
    }

    public String getAppSecret() {
        return appSecret;
    }

    public void setAppSecret(final String appSecret) {
        this.appSecret = appSecret;
    }

    public String getSignType() {
        return signType;
    }

    public void setSignType(final String signType) {
        this.signType = signType;
    }

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(final Integer enabled) {
        this.enabled = enabled;
    }
}
