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

import org.apache.shenyu.common.dto.PluginData;
import org.apache.shenyu.common.utils.GsonUtils;
import org.apache.shenyu.common.utils.Singleton;
import org.apache.shenyu.plugin.base.handler.PluginDataHandler;
import org.apache.shenyu.plugin.sign.custom.config.CustomSignPluginConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

public class CustomSignPluginHandler implements PluginDataHandler {

    private static final Logger LOG = LoggerFactory.getLogger(CustomSignPluginHandler.class);

    @Override
    public void handlerPlugin(final PluginData pluginData) {
        if (pluginData.getEnabled()) {
            CustomSignPluginConfig config = GsonUtils.getInstance().fromJson(pluginData.getConfig(), CustomSignPluginConfig.class);
            LOG.info("刷新配置内容 ： {}", GsonUtils.getInstance().toJson(config));
            if (Objects.isNull(Singleton.INST.get(CustomSignPluginConfig.class)) || !config.equals(Singleton.INST.get(CustomSignPluginConfig.class))) {
                Singleton.INST.single(CustomSignPluginConfig.class, config);
            }
        }
    }

    @Override
    public String pluginNamed() {
        return "custom_sign";
    }
}
