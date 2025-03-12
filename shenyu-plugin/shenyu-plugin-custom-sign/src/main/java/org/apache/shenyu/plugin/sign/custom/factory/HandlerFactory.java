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

package org.apache.shenyu.plugin.sign.custom.factory;

import com.google.common.collect.Maps;
import org.apache.shenyu.plugin.sign.custom.AppInfoDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.server.reactive.ServerHttpRequest;

import java.util.Map;

public class HandlerFactory {

    private static final Logger LOG = LoggerFactory.getLogger(HandlerFactory.class);

    private static final Map<String, SignHandler> HANDLER_MAP = Maps.newConcurrentMap();

    public static void register(final String type, final SignHandler signHandler) {
        HANDLER_MAP.put(type, signHandler);
    }

    public static boolean handle(final ServerHttpRequest request, final AppInfoDTO signInfo) {
        String signType = signInfo.getSignType();
        SignHandler handler = HANDLER_MAP.get(signType);
        if (null == handler) {
            LOG.error("无法获取签名验证处理器 signType: {}", signType);
            return false;
        }
        LOG.info("获取签名验证处理器 signType: {}, 开始处理签名信息", signType);
        return handler.handle(request, signInfo);
    }

}
