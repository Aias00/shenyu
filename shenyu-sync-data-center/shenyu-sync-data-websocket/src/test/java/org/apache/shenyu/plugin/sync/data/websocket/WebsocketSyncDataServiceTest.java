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

package org.apache.shenyu.plugin.sync.data.websocket;

import org.apache.shenyu.common.config.ShenyuConfig;
import org.apache.shenyu.common.timer.Timer;
import org.apache.shenyu.common.timer.WheelTimerFactory;
import org.apache.shenyu.plugin.sync.data.websocket.client.ShenyuWebsocketClient;
import org.apache.shenyu.plugin.sync.data.websocket.config.WebsocketConfig;
import org.apache.shenyu.sync.data.api.AuthDataSubscriber;
import org.apache.shenyu.sync.data.api.DiscoveryUpstreamDataSubscriber;
import org.apache.shenyu.sync.data.api.MetaDataSubscriber;
import org.apache.shenyu.sync.data.api.PluginDataSubscriber;
import org.apache.shenyu.sync.data.api.ProxySelectorDataSubscriber;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test cases for {@link WebsocketSyncDataService}.
 */
public final class WebsocketSyncDataServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    public void testMasterCheckKeepsOpenClientUntilRunningModeIsKnown() throws Exception {
        final Timer timer = mock(Timer.class);
        try (MockedStatic<WheelTimerFactory> timerFactory = mockStatic(WheelTimerFactory.class)) {
            timerFactory.when(WheelTimerFactory::getSharedTimer).thenReturn(timer);
            final WebsocketConfig websocketConfig = new WebsocketConfig();
            websocketConfig.setUrls(Collections.emptyList());
            final WebsocketSyncDataService service = new WebsocketSyncDataService(
                    websocketConfig,
                    new ShenyuConfig(),
                    mock(PluginDataSubscriber.class),
                    Collections.<MetaDataSubscriber>emptyList(),
                    Collections.<AuthDataSubscriber>emptyList(),
                    Collections.<ProxySelectorDataSubscriber>emptyList(),
                    Collections.<DiscoveryUpstreamDataSubscriber>emptyList());
            final ShenyuWebsocketClient client = mock(ShenyuWebsocketClient.class);
            when(client.isOpen()).thenReturn(true);
            when(client.getRunningMode()).thenReturn(null);
            Field clientsField = WebsocketSyncDataService.class.getDeclaredField("clients");
            clientsField.setAccessible(true);
            List<ShenyuWebsocketClient> clients = (List<ShenyuWebsocketClient>) clientsField.get(service);
            clients.add(client);
            Method masterCheck = WebsocketSyncDataService.class.getDeclaredMethod("masterCheck");
            masterCheck.setAccessible(true);

            masterCheck.invoke(service);

            assertTrue(clients.contains(client));
            verify(client, never()).nowClose();
            service.close();
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testMasterCheckClosesDisconnectedClient() throws Exception {
        final Timer timer = mock(Timer.class);
        try (MockedStatic<WheelTimerFactory> timerFactory = mockStatic(WheelTimerFactory.class)) {
            timerFactory.when(WheelTimerFactory::getSharedTimer).thenReturn(timer);
            final WebsocketConfig websocketConfig = new WebsocketConfig();
            websocketConfig.setUrls(Collections.emptyList());
            final WebsocketSyncDataService service = new WebsocketSyncDataService(
                    websocketConfig,
                    new ShenyuConfig(),
                    mock(PluginDataSubscriber.class),
                    Collections.<MetaDataSubscriber>emptyList(),
                    Collections.<AuthDataSubscriber>emptyList(),
                    Collections.<ProxySelectorDataSubscriber>emptyList(),
                    Collections.<DiscoveryUpstreamDataSubscriber>emptyList());
            final ShenyuWebsocketClient client = mock(ShenyuWebsocketClient.class);
            when(client.isOpen()).thenReturn(false);
            Field clientsField = WebsocketSyncDataService.class.getDeclaredField("clients");
            clientsField.setAccessible(true);
            List<ShenyuWebsocketClient> clients = (List<ShenyuWebsocketClient>) clientsField.get(service);
            clients.add(client);
            Method masterCheck = WebsocketSyncDataService.class.getDeclaredMethod("masterCheck");
            masterCheck.setAccessible(true);

            masterCheck.invoke(service);

            verify(client).nowClose();
            assertTrue(clients.isEmpty());
            service.close();
        }
    }
}
