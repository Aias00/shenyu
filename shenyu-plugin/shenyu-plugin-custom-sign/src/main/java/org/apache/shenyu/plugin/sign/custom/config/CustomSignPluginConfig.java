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

package org.apache.shenyu.plugin.sign.custom.config;

import java.io.Serializable;

/**
 * 签名插件配置信息.
 *
 */
public class CustomSignPluginConfig implements Serializable {

    /**
     * 请求app info 的url.
     */
    private String appUrl = "";

    /**
     * 签名请求延时 单位ms.
     */
    private Long delayMills = 5 * 1000 * 60L;

    /**
     * 获取签名请求延时.
     * @return 签名请求延时
     */
    public Long getDelayMills() {
        return delayMills;
    }

    /**
     * 设置签名请求延时.
     * @param delayMills 签名请求延时
     */
    public void setDelayMills(final Long delayMills) {
        this.delayMills = delayMills;
    }

    /**
     * 获取 app url.
     * @return app url
     */
    public String getAppUrl() {
        return appUrl;
    }

    /**
     * 设置 app url.
     * @param appUrl appurl
     */
    public void setAppUrl(final String appUrl) {
        this.appUrl = appUrl;
    }
}
