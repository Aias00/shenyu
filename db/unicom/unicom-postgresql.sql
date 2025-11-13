-- Licensed to the Apache Software Foundation (ASF) under one
-- or more contributor license agreements.  See the NOTICE file
-- distributed with this work for additional information
-- regarding copyright ownership.  The ASF licenses this file
-- to you under the Apache License, Version 2.0 (the
-- "License"); you may not use this file except in compliance
-- with the License.  You may obtain a copy of the License at
--
--     http://www.apache.org/licenses/LICENSE-2.0
--
-- Unless required by applicable law or agreed to in writing, software
-- distributed under the License is distributed on an "AS IS" BASIS,
-- WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
-- See the License for the specific language governing permissions and
-- limitations under the License.

-- this file works for PostgreSQL.
INSERT INTO plugin (id, name, config, role, sort, enabled) VALUES ('1851223315614683136', 'license', '{"url":"localhost:6379"}', 'Authentication', 99, 1) ON CONFLICT DO NOTHING;

INSERT INTO plugin (id, name, config, role, sort, enabled) VALUES ('1635193768842543115', 'token_info', '{"tokenName":"dgcc_authorization","tokenCacheKeyPrefix":"EXPOS:TOKEN:USER:","infoKeyName":"dgcc_userinfo","url":"localhost:6379"}', 'Authentication', 96, 1) ON CONFLICT DO NOTHING;

INSERT INTO plugin (id, name, config, role, sort, enabled) VALUES ('1594532339244625920', 'FrequencyLimiter', '{"mode":"standalone","master":"master","url":"localhost:6379","password":"password4redis"}', 'DataService', 22, 1) ON CONFLICT DO NOTHING;
INSERT INTO plugin (id, name, config, role, sort, enabled) VALUES ('1595299545754157056', 'TimeLimiter', NULL, 'DataService', 21, 1) ON CONFLICT DO NOTHING;
INSERT INTO plugin (id, name, config, role, sort, enabled) VALUES ('1608640485597585408', 'RequestEncrypt', '{"mode":"standalone","master":"master","url":"localhost:6379","password":"password4redis"}', 'DataService', 25, 1) ON CONFLICT DO NOTHING;
INSERT INTO plugin (id, name, config, role, sort, enabled) VALUES ('1610902946579136512', 'ResponseEncrypt', NULL, 'DataService', 416, 1) ON CONFLICT DO NOTHING;

INSERT INTO plugin (id, name, config, role, sort, enabled) VALUES ('1610902946579136513', 'operationEs', NULL, 'Logging', 190, 1) ON CONFLICT DO NOTHING;

INSERT INTO plugin (id, name, config, role, sort, enabled) VALUES ('1610902946579136514', 'custom_sign', '{"url":"localhost:6379"}', 'Authentication', 190, 1) ON CONFLICT DO NOTHING;

INSERT INTO plugin (id, name, config, role, sort, enabled) VALUES ('1610902946579136515', 'operationKafka', NULL, 'Logging', 190, 1) ON CONFLICT DO NOTHING;

/*insert plugin_handle data for FrequencyLimiter */
INSERT INTO plugin_handle VALUES ('1722804548510507031', '1594532339244625920', 'master', 'master', 2, 3, 3, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507032', '1594532339244625920', 'mode', 'mode', 2, 3, 4, '{"required":"0","defaultValue":"standalone","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507033', '1594532339244625920', 'database', 'database', 1, 3, 2, '{"required":"1","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507034', '1594532339244625920', 'url', 'url', 2, 3, 5, '{"required":"1","defaultValue":"localhost:3306","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507035', '1594532339244625920', 'password', 'password', 2, 3, 6, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507036', '1594532339244625920', 'maxIdle', 'maxIdle', 1, 3, 7, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507037', '1594532339244625920', 'minIdle', 'minIdle', 1, 3, 8, '{"required":"0","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507038', '1594532339244625920', 'maxActive', 'maxActive', 1, 3, 9, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;

/*insert plugin_handle data for RequestEncrypt */
INSERT INTO plugin_handle VALUES ('1722804548510507041', '1608640485597585408', 'database', 'database', 1, 3, 2, '{"required":"1","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507042', '1608640485597585408', 'master', 'master', 2, 3, 3, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507043', '1608640485597585408', 'mode', 'mode', 2, 3, 4, '{"required":"0","defaultValue":"standalone","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507044', '1608640485597585408', 'url', 'url', 2, 3, 5, '{"required":"1","defaultValue":"localhost:3306","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507045', '1608640485597585408', 'password', 'password', 2, 3, 6, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507046', '1608640485597585408', 'maxIdle', 'maxIdle', 1, 3, 7, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507047', '1608640485597585408', 'minIdle', 'minIdle', 1, 3, 8, '{"required":"0","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507048', '1608640485597585408', 'maxActive', 'maxActive', 1, 3, 9, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;


/*insert plugin_handle data for token_info */
INSERT INTO plugin_handle VALUES ('1722804548510507051', '1635193768842543115', 'tokenName', 'token在请求头中的名称', 2, 3, 0, '{"required":"1","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507052', '1635193768842543115', 'tokenCacheKeyPrefix', '用户信息缓存key', 2, 3, 0, '{"required":"1","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507053', '1635193768842543115', 'infoKeyName', '用户信息存入请求头key', 2, 3, 0, '{"required":"1","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507054', '1635193768842543115', 'database', 'database', 1, 3, 2, '{"required":"1","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507055', '1635193768842543115', 'master', 'master', 2, 3, 3, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507056', '1635193768842543115', 'mode', 'mode', 2, 3, 4, '{"required":"0","defaultValue":"standalone","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507057', '1635193768842543115', 'url', 'url', 2, 3, 5, '{"required":"1","defaultValue":"localhost:3306","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507058', '1635193768842543115', 'password', 'password', 2, 3, 6, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507059', '1635193768842543115', 'maxIdle', 'maxIdle', 1, 3, 7, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507060', '1635193768842543115', 'minIdle', 'minIdle', 1, 3, 8, '{"required":"0","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507061', '1635193768842543115', 'maxActive', 'maxActive', 1, 3, 9, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;

/*insert plugin_handle data for license */
INSERT INTO plugin_handle VALUES ('1722804548510507062', '1851223315614683136', 'master', 'master', 2, 3, 3, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507063', '1851223315614683136', 'mode', 'mode', 2, 3, 4, '{"required":"0","defaultValue":"standalone","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507064', '1851223315614683136', 'database', 'database', 1, 3, 2, '{"required":"1","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507065', '1851223315614683136', 'url', 'url', 2, 3, 5, '{"required":"1","defaultValue":"localhost:3306","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507066', '1851223315614683136', 'password', 'password', 2, 3, 6, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507067', '1851223315614683136', 'maxIdle', 'maxIdle', 1, 3, 7, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507068', '1851223315614683136', 'minIdle', 'minIdle', 1, 3, 8, '{"required":"0","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507069', '1851223315614683136', 'maxActive', 'maxActive', 1, 3, 9, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;

/*insert plugin_handle data for operationEs */
INSERT INTO plugin_handle VALUES ('1722804548510507070', '1610902946579136513', 'host', 'host', 2, 3, 1, '{"required":"1","defaultValue":"localhost"}', '2022-06-19 22:00:00', '2022-06-19 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507071', '1610902946579136513', 'port', 'port', 2, 3, 2, '{"required":"1","defaultValue":"9200"}', '2022-06-19 22:00:00', '2022-06-19 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507072', '1610902946579136513', 'username', 'username', 2, 3, 3, '{"required":"0","defaultValue":""}', '2022-08-20 22:00:00', '2022-08-20 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507073', '1610902946579136513', 'password', 'password', 2, 3, 4, '{"required":"0","defaultValue":""}', '2022-08-20 22:00:00', '2022-08-20 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507074', '1610902946579136513', 'authCache', 'authCache', 2, 3, 5, '{"required":"0","defaultValue":"","placeholder":"true|false"}', '2022-08-20 22:00:00', '2022-08-20 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507075', '1610902946579136513', 'sampleRate', 'sampleRate', 2, 3, 6, '{"required":"0","defaultValue":"1","placeholder":"optional,0,0.01~1"}', '2022-06-19 22:00:00', '2022-06-19 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507076', '1610902946579136513', 'maxResponseBody', 'maxResponseBody', 1, 3, 7, '{"required":"0","defaultValue":524288}', '2022-06-19 22:00:00', '2022-06-19 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507077', '1610902946579136513', 'maxRequestBody', 'maxRequestBody', 1, 3, 8, '{"required":"0","defaultValue":524288}', '2022-06-19 22:00:00', '2022-06-19 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507078', '1610902946579136513', 'compressAlg', 'compressAlg', 3, 3, 9, '{"required":"0","defaultValue":"none"}', '2022-06-19 22:00:00', '2022-06-19 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507079', '1610902946579136513', 'indexName', 'indexName', 2, 3, 10, '{"required":"0","defaultValue":"shenyu-access-logging"}', '2022-06-19 22:00:00', '2022-06-19 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507080', '1610902946579136513', 'sampleRate', 'sampleRate', 2, 1, 2, '{"required":"0","defaultValue":"","placeholder":"optional,0,0.01~1"}', '2022-06-19 22:00:00', '2022-06-19 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507081', '1610902946579136513', 'database', 'database', 1, 3, 2, '{"required":"0","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507082', '1610902946579136513', 'master', 'master', 2, 3, 3, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507083', '1610902946579136513', 'mode', 'mode', 2, 3, 4, '{"required":"0","defaultValue":"standalone","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507084', '1610902946579136513', 'url', 'url', 2, 3, 5, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507085', '1610902946579136513', 'redisPassword', 'redisPassword', 2, 3, 6, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507086', '1610902946579136513', 'maxIdle', 'maxIdle', 1, 3, 7, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507087', '1610902946579136513', 'minIdle', 'minIdle', 1, 3, 8, '{"required":"0","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507088', '1610902946579136513', 'maxActive', 'maxActive', 1, 3, 9, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507089', '1610902946579136513', 'maxWait', 'maxWait', 3, 3, 10, '{"required":"0","defaultValue":"-1","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;

/*insert plugin_handle data for operationKafka */
INSERT INTO plugin_handle VALUES ('1722804548510507171', '1610902946579136515', 'topic', 'topic', 2, 3, 1, '{"required":"1","defaultValue":"shenyu-access-logging"}', '2022-07-04 22:00:00', '2022-07-04 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507172', '1610902946579136515', 'namesrvAddr', 'namesrvAddr', 2, 3, 2, '{"required":"1","defaultValue":"localhost:9092"}', '2022-07-04 22:00:00', '2022-07-04 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507173', '1610902946579136515', 'sampleRate', 'sampleRate', 2, 3, 4, '{"required":"0","defaultValue":"1","placeholder":"optional,0,0.01~1"}', '2022-07-04 22:00:00', '2022-07-04 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507174', '1610902946579136515', 'maxResponseBody', 'maxResponseBody', 1, 3, 5, '{"required":"0","defaultValue":524288}', '2022-07-04 22:00:00', '2022-07-04 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507175', '1610902946579136515', 'maxRequestBody', 'maxRequestBody', 1, 3, 6, '{"required":"0","defaultValue":524288}', '2022-07-04 22:00:00', '2022-07-04 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507176', '1610902946579136515', 'compressAlg', 'compressAlg', 3, 3, 7, '{"required":"0","defaultValue":"none"}', '2022-07-04 22:00:00', '2022-07-04 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507177', '1610902946579136515', 'securityProtocol', 'securityProtocol', 3, 3, 8, '{"required":"0","defaultValue":""}', '2022-09-01 22:00:00', '2022-09-01 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507178', '1610902946579136515', 'saslMechanism', 'saslMechanism', 3, 3, 9,'{"required":"0","defaultValue":""}', '2022-07-04 22:00:00', '2022-09-01 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507179', '1610902946579136515', 'userName', 'userName', 2, 3, 10, '{"required":"0","defaultValue":""}', '2022-09-01 22:00:00', '2022-09-01 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507180', '1610902946579136515', 'passWord', 'passWord', 2, 3, 11, '{"required":"0","defaultValue":""}', '2022-09-01 22:00:00', '2022-09-01 22:00:00') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507181', '1610902946579136515', 'database', 'database', 1, 3, 2, '{"required":"0","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507182', '1610902946579136515', 'master', 'master', 2, 3, 3, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507183', '1610902946579136515', 'mode', 'mode', 2, 3, 4, '{"required":"0","defaultValue":"standalone","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507184', '1610902946579136515', 'url', 'url', 2, 3, 5, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507185', '1610902946579136515', 'redisPassword', 'redisPassword', 2, 3, 6, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507186', '1610902946579136515', 'maxIdle', 'maxIdle', 1, 3, 7, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507187', '1610902946579136515', 'minIdle', 'minIdle', 1, 3, 8, '{"required":"0","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507188', '1610902946579136515', 'maxActive', 'maxActive', 1, 3, 9, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507189', '1610902946579136515', 'maxWait', 'maxWait', 3, 3, 10, '{"required":"0","defaultValue":"-1","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;

/*insert plugin_handle data for license */
INSERT INTO plugin_handle VALUES ('1722804548510507090', '1610902946579136514', 'master', 'master', 2, 3, 3, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507091', '1610902946579136514', 'mode', 'mode', 2, 3, 4, '{"required":"0","defaultValue":"standalone","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507092', '1610902946579136514', 'database', 'database', 1, 3, 2, '{"required":"1","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507093', '1610902946579136514', 'url', 'url', 2, 3, 5, '{"required":"1","defaultValue":"localhost:3306","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507094', '1610902946579136514', 'password', 'password', 2, 3, 6, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507095', '1610902946579136514', 'maxIdle', 'maxIdle', 1, 3, 7, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507096', '1610902946579136514', 'minIdle', 'minIdle', 1, 3, 8, '{"required":"0","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507097', '1610902946579136514', 'maxActive', 'maxActive', 1, 3, 9, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510507098', '1610902946579136514', 'delayMills', 'delayMills', 1, 3, 10, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;


/*insert plugin_handle data for custom_sign */
INSERT INTO plugin_handle VALUES ('1722804548510508090', '1610902946579136514', 'cacheKey', 'cacheKey', 2, 3, 0, '{"required":"1","defaultValue":"EXPOS:ADMIN:SYS_APP_PARTNER_LIST","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510508091', '1610902946579136514', 'database', 'database', 1, 3, 2, '{"required":"1","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510508092', '1610902946579136514', 'master', 'master', 2, 3, 3, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510508093', '1610902946579136514', 'mode', 'mode', 2, 3, 4, '{"required":"0","defaultValue":"standalone","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510508094', '1610902946579136514', 'url', 'url', 2, 3, 5, '{"required":"1","defaultValue":"localhost:3306","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510508095', '1610902946579136514', 'password', 'password', 2, 3, 6, '{"required":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510508096', '1610902946579136514', 'maxIdle', 'maxIdle', 1, 3, 7, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510508097', '1610902946579136514', 'minIdle', 'minIdle', 1, 3, 8, '{"required":"0","defaultValue":"0","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;
INSERT INTO plugin_handle VALUES ('1722804548510508098', '1610902946579136514', 'maxActive', 'maxActive', 1, 3, 9, '{"required":"0","defaultValue":"8","rule":""}', '2022-05-25 18:02:53', '2022-05-25 18:02:53') ON CONFLICT DO NOTHING;

/* token_info resource */
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1635193768842543116', '1346775491550474240', 'token_info', 'token_info', '/plug/token_info', 'token_info', 1, 0, 'block', 0, 0, '', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1635193768850931812', '1635193768842543116', 'SHENYU.BUTTON.PLUGIN.SELECTOR.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:token_infoSelector:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1635193768859320420', '1635193768842543116', 'SHENYU.BUTTON.PLUGIN.SELECTOR.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:token_infoSelector:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1635193768867708038', '1635193768842543116', 'SHENYU.BUTTON.PLUGIN.SELECTOR.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:token_infoSelector:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1635193768876097636', '1635193768842543116', 'SHENYU.BUTTON.PLUGIN.SELECTOR.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:token_infoSelector:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1635193768880291940', '1635193768842543116', 'SHENYU.BUTTON.PLUGIN.RULE.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:token_infoRule:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1635193768888680548', '1635193768842543116', 'SHENYU.BUTTON.PLUGIN.RULE.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:token_infoRule:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1635193768897069156', '1635193768842543116', 'SHENYU.BUTTON.PLUGIN.RULE.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:token_infoRule:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1635193768905457764', '1635193768842543116', 'SHENYU.BUTTON.PLUGIN.RULE.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:token_infoRule:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1635193768913846372', '1635193768842543116', 'SHENYU.BUTTON.PLUGIN.SYNCHRONIZE', '', '', '', 2, 0, '', 1, 0, 'plugin:token_info:modify', 1) ON CONFLICT DO NOTHING;


/* license resource */
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1851223525346676736', '1346775491550474240', 'license', 'license', '/plug/license', 'license', 1, 0, 'block', 0, 0, '', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1851223525346676737', '1851223525346676736', 'SHENYU.BUTTON.PLUGIN.SELECTOR.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:licenseSelector:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1851223525346676738', '1851223525346676736', 'SHENYU.BUTTON.PLUGIN.SELECTOR.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:licenseSelector:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1851223525346676739', '1851223525346676736', 'SHENYU.BUTTON.PLUGIN.SELECTOR.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:licenseSelector:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1851223525346676740', '1851223525346676736', 'SHENYU.BUTTON.PLUGIN.SELECTOR.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:licenseSelector:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1851223525346676741', '1851223525346676736', 'SHENYU.BUTTON.PLUGIN.RULE.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:licenseRule:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1851223525346676742', '1851223525346676736', 'SHENYU.BUTTON.PLUGIN.RULE.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:licenseRule:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1851223525346676743', '1851223525346676736', 'SHENYU.BUTTON.PLUGIN.RULE.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:licenseRule:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1851223525346676744', '1851223525346676736', 'SHENYU.BUTTON.PLUGIN.RULE.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:licenseRule:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1851223525346676745', '1851223525346676736', 'SHENYU.BUTTON.PLUGIN.SYNCHRONIZE', '', '', '', 2, 0, '', 1, 0, 'plugin:license:modify', 1) ON CONFLICT DO NOTHING;

/** FrequencyLimiter **/
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1594532339244625921', '1346775491550474240', 'FrequencyLimiter', 'FrequencyLimiter', '/plug/FrequencyLimiter', 'FrequencyLimiter', 1, 0, 'block', 0, 0, '', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1594532339378843648', '1594532339244625921', 'SHENYU.BUTTON.PLUGIN.SELECTOR.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:FrequencyLimiterSelector:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1594532339479506944', '1594532339244625921', 'SHENYU.BUTTON.PLUGIN.SELECTOR.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:FrequencyLimiterSelector:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1594532339592753152', '1594532339244625921', 'SHENYU.BUTTON.PLUGIN.SELECTOR.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:FrequencyLimiterSelector:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1594532339693416448', '1594532339244625921', 'SHENYU.BUTTON.PLUGIN.SELECTOR.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:FrequencyLimiterSelector:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1594532339781496832', '1594532339244625921', 'SHENYU.BUTTON.PLUGIN.RULE.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:FrequencyLimiterRule:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1594532339869577216', '1594532339244625921', 'SHENYU.BUTTON.PLUGIN.RULE.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:FrequencyLimiterRule:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1594532339961851904', '1594532339244625921', 'SHENYU.BUTTON.PLUGIN.RULE.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:FrequencyLimiterRule:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1594532340045737984', '1594532339244625921', 'SHENYU.BUTTON.PLUGIN.RULE.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:FrequencyLimiterRule:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1594532340150595584', '1594532339244625921', 'SHENYU.BUTTON.PLUGIN.SYNCHRONIZE', '', '', '', 2, 0, '', 1, 0, 'plugin:FrequencyLimiter:modify', 1) ON CONFLICT DO NOTHING;

/** TimeLimiter **/
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1595299546211336192', '1346775491550474240', 'TimeLimiter', 'TimeLimiter', '/plug/TimeLimiter', 'TimeLimiter', 1, 0, 'block', 0, 0, '', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1595299546504937472', '1595299546211336192', 'SHENYU.BUTTON.PLUGIN.SELECTOR.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:TimeLimiterSelector:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1595299546739818496', '1595299546211336192', 'SHENYU.BUTTON.PLUGIN.SELECTOR.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:TimeLimiterSelector:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1595299546949533696', '1595299546211336192', 'SHENYU.BUTTON.PLUGIN.SELECTOR.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:TimeLimiterSelector:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1595299547146665984', '1595299546211336192', 'SHENYU.BUTTON.PLUGIN.SELECTOR.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:TimeLimiterSelector:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1595299547331215360', '1595299546211336192', 'SHENYU.BUTTON.PLUGIN.RULE.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:TimeLimiterRule:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1595299547545124864', '1595299546211336192', 'SHENYU.BUTTON.PLUGIN.RULE.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:TimeLimiterRule:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1595299547733868544', '1595299546211336192', 'SHENYU.BUTTON.PLUGIN.RULE.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:TimeLimiterRule:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1595299547935195136', '1595299546211336192', 'SHENYU.BUTTON.PLUGIN.RULE.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:TimeLimiterRule:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1595299548136521728', '1595299546211336192', 'SHENYU.BUTTON.PLUGIN.SYNCHRONIZE', '', '', '', 2, 0, '', 1, 0, 'plugin:TimeLimiter:modify', 1) ON CONFLICT DO NOTHING;

/** RequestEncrypt **/
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1608640485597585409', '1346775491550474240', 'RequestEncrypt', 'RequestEncrypt', '/plug/RequestEncrypt', 'RequestEncrypt', 1, 0, 'block', 0, 0, '', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1608640485702443008', '1608640485597585409', 'SHENYU.BUTTON.PLUGIN.SELECTOR.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:RequestEncryptSelector:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1608640485786329088', '1608640485597585409', 'SHENYU.BUTTON.PLUGIN.SELECTOR.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:RequestEncryptSelector:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1608640485857632256', '1608640485597585409', 'SHENYU.BUTTON.PLUGIN.SELECTOR.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:RequestEncryptSelector:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1608640485924741120', '1608640485597585409', 'SHENYU.BUTTON.PLUGIN.SELECTOR.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:RequestEncryptSelector:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1608640486046375936', '1608640485597585409', 'SHENYU.BUTTON.PLUGIN.RULE.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:RequestEncryptRule:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1608640486121873408', '1608640485597585409', 'SHENYU.BUTTON.PLUGIN.RULE.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:RequestEncryptRule:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1608640486205759488', '1608640485597585409', 'SHENYU.BUTTON.PLUGIN.RULE.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:RequestEncryptRule:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1608640486310617088', '1608640485597585409', 'SHENYU.BUTTON.PLUGIN.RULE.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:RequestEncryptRule:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1608640486390308864', '1608640485597585409', 'SHENYU.BUTTON.PLUGIN.SYNCHRONIZE', '', '', '', 2, 0, '', 1, 0, 'plugin:RequestEncrypt:modify', 1) ON CONFLICT DO NOTHING;

/** ResponseEncrypt **/
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902946591719424', '1346775491550474240', 'ResponseEncrypt', 'ResponseEncrypt', '/plug/ResponseEncrypt', 'ResponseEncrypt', 1, 0, 'block', 0, 0, '', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902946763685888', '1610902946591719424', 'SHENYU.BUTTON.PLUGIN.SELECTOR.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:ResponseEncryptSelector:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902946881126400', '1610902946591719424', 'SHENYU.BUTTON.PLUGIN.SELECTOR.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:ResponseEncryptSelector:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947002761216', '1610902946591719424', 'SHENYU.BUTTON.PLUGIN.SELECTOR.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:ResponseEncryptSelector:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947128590336', '1610902946591719424', 'SHENYU.BUTTON.PLUGIN.SELECTOR.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:ResponseEncryptSelector:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947258613760', '1610902946591719424', 'SHENYU.BUTTON.PLUGIN.RULE.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:ResponseEncryptRule:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947405414400', '1610902946591719424', 'SHENYU.BUTTON.PLUGIN.RULE.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:ResponseEncryptRule:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947518660608', '1610902946591719424', 'SHENYU.BUTTON.PLUGIN.RULE.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:ResponseEncryptRule:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947661266944', '1610902946591719424', 'SHENYU.BUTTON.PLUGIN.RULE.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:ResponseEncryptRule:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513152', '1610902946591719424', 'SHENYU.BUTTON.PLUGIN.SYNCHRONIZE', '', '', '', 2, 0, '', 1, 0, 'plugin:ResponseEncrypt:modify', 1) ON CONFLICT DO NOTHING;

/** operationEs **/
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513153', '1346775491550474240', 'operationEs', 'operationEs', '/plug/operationEs', 'operationEs', 1, 0, 'pic-center', 0, 0, '', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513154', '1610902947774513153', 'SHENYU.BUTTON.PLUGIN.SELECTOR.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:operationEsSelector:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513155', '1610902947774513153', 'SHENYU.BUTTON.PLUGIN.SELECTOR.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:operationEsSelector:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513156', '1610902947774513153', 'SHENYU.BUTTON.PLUGIN.SELECTOR.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:operationEsSelector:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513157', '1610902947774513153', 'SHENYU.BUTTON.PLUGIN.SELECTOR.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:operationEsSelector:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513158', '1610902947774513153', 'SHENYU.BUTTON.PLUGIN.RULE.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:operationEsRule:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513159', '1610902947774513153', 'SHENYU.BUTTON.PLUGIN.RULE.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:operationEsRule:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513160', '1610902947774513153', 'SHENYU.BUTTON.PLUGIN.RULE.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:operationEsRule:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513161', '1610902947774513153', 'SHENYU.BUTTON.PLUGIN.RULE.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:operationEsRule:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513162', '1610902947774513153', 'SHENYU.BUTTON.PLUGIN.SYNCHRONIZE', '', '', '', 2, 0, '', 1, 0, 'plugin:operationEs:modify', 1) ON CONFLICT DO NOTHING;

/** operationKafka **/
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1534585531108565113', '1346775491550474240', 'operationKafka', 'operationKafka', '/plug/operationKafka', 'operationKafka', 1, 0, 'pic-center', 0, 0, '', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1534585531108565114', '1534585531108565113', 'SHENYU.BUTTON.PLUGIN.SELECTOR.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:operationKafkaSelector:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1534585531108565115', '1534585531108565113', 'SHENYU.BUTTON.PLUGIN.SELECTOR.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:operationKafkaSelector:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1534585531108565116', '1534585531108565113', 'SHENYU.BUTTON.PLUGIN.SELECTOR.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:operationKafkaSelector:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1534585531108565117', '1534585531108565113', 'SHENYU.BUTTON.PLUGIN.SELECTOR.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:operationKafkaSelector:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1534585531108565118', '1534585531108565113', 'SHENYU.BUTTON.PLUGIN.RULE.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:operationKafkaRule:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1534585531108565119', '1534585531108565113', 'SHENYU.BUTTON.PLUGIN.RULE.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:operationKafkaRule:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1534585531108565120', '1534585531108565113', 'SHENYU.BUTTON.PLUGIN.RULE.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:operationKafkaRule:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1534585531108565121', '1534585531108565113', 'SHENYU.BUTTON.PLUGIN.RULE.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:operationKafkaRule:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1534585531108565122', '1534585531108565113', 'SHENYU.BUTTON.PLUGIN.SYNCHRONIZE', '', '', '', 2, 0, '', 1, 0, 'plugin:operationKafka:modify', 1) ON CONFLICT DO NOTHING;

/** CustomSign **/
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513163', '1346775491550474240', 'customSign', 'customSign', '/plug/customSign', 'customSign', 1, 0, 'pic-center', 0, 0, '', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513164', '1610902947774513163', 'SHENYU.BUTTON.PLUGIN.SELECTOR.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:customSignSelector:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513165', '1610902947774513163', 'SHENYU.BUTTON.PLUGIN.SELECTOR.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:customSignSelector:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513166', '1610902947774513163', 'SHENYU.BUTTON.PLUGIN.SELECTOR.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:customSignSelector:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513167', '1610902947774513163', 'SHENYU.BUTTON.PLUGIN.SELECTOR.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:customSignSelector:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513168', '1610902947774513163', 'SHENYU.BUTTON.PLUGIN.RULE.ADD', '', '', '', 2, 0, '', 1, 0, 'plugin:customSignRule:add', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513169', '1610902947774513163', 'SHENYU.BUTTON.PLUGIN.RULE.QUERY', '', '', '', 2, 0, '', 1, 0, 'plugin:customSignRule:query', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513170', '1610902947774513163', 'SHENYU.BUTTON.PLUGIN.RULE.EDIT', '', '', '', 2, 0, '', 1, 0, 'plugin:customSignRule:edit', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513171', '1610902947774513163', 'SHENYU.BUTTON.PLUGIN.RULE.DELETE', '', '', '', 2, 0, '', 1, 0, 'plugin:customSignRule:delete', 1) ON CONFLICT DO NOTHING;
INSERT INTO resource (id, parent_id, title, name, url, component, resource_type, sort, icon, is_leaf, is_route, perms, status) VALUES ('1610902947774513172', '1610902947774513163', 'SHENYU.BUTTON.PLUGIN.SYNCHRONIZE', '', '', '', 2, 0, '', 1, 0, 'plugin:customSign:modify', 1) ON CONFLICT DO NOTHING;

/* token_info */
INSERT INTO permission (id, object_id, resource_id) VALUES ('1674315528022274148', '1346358560427216896', '1635193768842543116') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1635193768850931813', '1346358560427216896', '1635193768850931812') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1635193768859320421', '1346358560427216896', '1635193768859320420') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1635193768867708039', '1346358560427216896', '1635193768867708038') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1635193768876097637', '1346358560427216896', '1635193768876097636') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1635193768880291941', '1346358560427216896', '1635193768880291940') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1635193768888680549', '1346358560427216896', '1635193768888680548') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1635193768897069157', '1346358560427216896', '1635193768897069156') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1635193768905457765', '1346358560427216896', '1635193768905457764') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1635193768913846373', '1346358560427216896', '1635193768913846372') ON CONFLICT DO NOTHING;

/* license */
INSERT INTO permission (id, object_id, resource_id) VALUES ('1851224028927483904', '1346358560427216896', '1851223525346676736') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1851224028927483905', '1346358560427216896', '1851223525346676737') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1851224028927483906', '1346358560427216896', '1851223525346676738') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1851224028927483907', '1346358560427216896', '1851223525346676739') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1851224028927483908', '1346358560427216896', '1851223525346676740') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1851224028927483909', '1346358560427216896', '1851223525346676741') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1851224028927483910', '1346358560427216896', '1851223525346676742') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1851224028927483911', '1346358560427216896', '1851223525346676743') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1851224028927483912', '1346358560427216896', '1851223525346676744') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1851224028927483913', '1346358560427216896', '1851223525346676745') ON CONFLICT DO NOTHING;

/* data-service */
INSERT INTO permission (id, object_id, resource_id) VALUES ('1579748490078314496', '1346358560427216896', '1579748490007011328') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1579748490615185408', '1346358560427216896', '1579748490577436672') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1579748490808123393', '1346358560427216896', '1579748490808123392') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1579748490971701249', '1346358560427216896', '1579748490971701248') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1579748491252719617', '1346358560427216896', '1579748491252719616') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1579748491458240513', '1346358560427216896', '1579748491458240512') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1579748491839922177', '1346358560427216896', '1579748491839922176') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1579748492129329153', '1346358560427216896', '1579748492129329152') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1579748492397764609', '1346358560427216896', '1579748492397764608') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1579748492716531713', '1346358560427216896', '1579748492716531712') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1594532339248820224', '1346358560427216896', '1594532339244625921') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1594532339378843649', '1346358560427216896', '1594532339378843648') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1594532339479506945', '1346358560427216896', '1594532339479506944') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1594532339592753153', '1346358560427216896', '1594532339592753152') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1594532339693416449', '1346358560427216896', '1594532339693416448') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1594532339781496833', '1346358560427216896', '1594532339781496832') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1594532339869577217', '1346358560427216896', '1594532339869577216') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1594532339961851905', '1346358560427216896', '1594532339961851904') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1594532340045737985', '1346358560427216896', '1594532340045737984') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1594532340150595585', '1346358560427216896', '1594532340150595584') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1595299546215530496', '1346358560427216896', '1595299546211336192') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1595299546538491904', '1346358560427216896', '1595299546504937472') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1595299546739818497', '1346358560427216896', '1595299546739818496') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1595299546953728000', '1346358560427216896', '1595299546949533696') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1595299547146665985', '1346358560427216896', '1595299547146665984') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1595299547331215361', '1346358560427216896', '1595299547331215360') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1595299547545124865', '1346358560427216896', '1595299547545124864') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1595299547733868545', '1346358560427216896', '1595299547733868544') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1595299547935195137', '1346358560427216896', '1595299547935195136') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1595299548136521729', '1346358560427216896', '1595299548136521728') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640485601779712', '1346358560427216896', '1608640485597585409') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640485706637312', '1346358560427216896', '1608640485702443008') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640485786329089', '1346358560427216896', '1608640485786329088') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640485857632257', '1346358560427216896', '1608640485857632256') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640485924741121', '1346358560427216896', '1608640485924741120') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640486050570240', '1346358560427216896', '1608640486046375936') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640486121873409', '1346358560427216896', '1608640486121873408') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640486205759489', '1346358560427216896', '1608640486205759488') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640486314811392', '1346358560427216896', '1608640486310617088') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640486394503168', '1346358560427216896', '1608640486390308864') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902946604302336', '1346358560427216896', '1610902946591719424') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902946772074496', '1346358560427216896', '1610902946763685888') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902946885320704', '1346358560427216896', '1610902946881126400') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947002761217', '1346358560427216896', '1610902947002761216') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947132784640', '1346358560427216896', '1610902947128590336') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947262808064', '1346358560427216896', '1610902947258613760') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947409608704', '1346358560427216896', '1610902947405414400') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947518660609', '1346358560427216896', '1610902947518660608') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947661266945', '1346358560427216896', '1610902947661266944') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947661266946', '1346358560427216896', '1610902947774513152') ON CONFLICT DO NOTHING;

/* operationElasticsearch */
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947661266947', '1346358560427216896', '1610902947774513153') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947661266948', '1346358560427216896', '1610902947774513154') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947661266949', '1346358560427216896', '1610902947774513155') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947661266950', '1346358560427216896', '1610902947774513156') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947661266951', '1346358560427216896', '1610902947774513157') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947661266952', '1346358560427216896', '1610902947774513158') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947661266953', '1346358560427216896', '1610902947774513159') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947661266954', '1346358560427216896', '1610902947774513160') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947661266955', '1346358560427216896', '1610902947774513161') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947661266956', '1346358560427216896', '1610902947774513162') ON CONFLICT DO NOTHING;

/* operationElasticsearch */
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947662266947', '1346358560427216896', '1534585531108565113') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947662266948', '1346358560427216896', '1534585531108565114') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947662266949', '1346358560427216896', '1534585531108565115') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947662266950', '1346358560427216896', '1534585531108565116') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947662266951', '1346358560427216896', '1534585531108565117') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947662266952', '1346358560427216896', '1534585531108565118') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947662266953', '1346358560427216896', '1534585531108565119') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947662266954', '1346358560427216896', '1534585531108565120') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947662266955', '1346358560427216896', '1534585531108565121') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1610902947662266956', '1346358560427216896', '1534585531108565122') ON CONFLICT DO NOTHING;

/* customSign */
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640486314812392', '1346358560427216896', '1610902947774513163') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640486314812393', '1346358560427216896', '1610902947774513164') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640486314812394', '1346358560427216896', '1610902947774513165') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640486314812395', '1346358560427216896', '1610902947774513166') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640486314812396', '1346358560427216896', '1610902947774513167') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640486314812397', '1346358560427216896', '1610902947774513168') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640486314812398', '1346358560427216896', '1610902947774513169') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640486314812399', '1346358560427216896', '1610902947774513170') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640486314812400', '1346358560427216896', '1610902947774513171') ON CONFLICT DO NOTHING;
INSERT INTO permission (id, object_id, resource_id) VALUES ('1608640486314812401', '1346358560427216896', '1610902947774513172') ON CONFLICT DO NOTHING;

INSERT INTO namespace_plugin_rel (id, namespace_id, plugin_id, config, sort, enabled, date_created, date_updated) VALUES ('1801816010882822187','649330b6-c2d7-4edc-be8e-8a54df9eb385','1851223315614683136', '{"url":"localhost:6379"}', 99, 0, '2022-05-25 18:02:53.000', '2022-05-25 18:02:53.000') ON CONFLICT DO NOTHING;
INSERT INTO namespace_plugin_rel (id, namespace_id, plugin_id, config, sort, enabled, date_created, date_updated) VALUES ('1801816010882822188','649330b6-c2d7-4edc-be8e-8a54df9eb385','1635193768842543115', '{"tokenName":"dgcc_authorization","tokenCacheKeyPrefix":"EXPOS:TOKEN:USER:","infoKeyName":"dgcc_userinfo","url":"localhost:6379"}', 96, 0, '2022-05-25 18:02:53.000', '2022-05-25 18:02:53.000') ON CONFLICT DO NOTHING;
INSERT INTO namespace_plugin_rel (id, namespace_id, plugin_id, config, sort, enabled, date_created, date_updated) VALUES ('1801816010882822189','649330b6-c2d7-4edc-be8e-8a54df9eb385','1594532339244625920', '{"mode":"standalone","master":"master","url":"localhost:6379","password":"password4redis"}', 22, 0, '2022-05-25 18:02:53.000', '2022-05-25 18:02:53.000') ON CONFLICT DO NOTHING;
INSERT INTO namespace_plugin_rel (id, namespace_id, plugin_id, config, sort, enabled, date_created, date_updated) VALUES ('1801816010882822190','649330b6-c2d7-4edc-be8e-8a54df9eb385','1595299545754157056', NULL, 21, 0, '2022-05-25 18:02:53.000', '2022-05-25 18:02:53.000') ON CONFLICT DO NOTHING;
INSERT INTO namespace_plugin_rel (id, namespace_id, plugin_id, config, sort, enabled, date_created, date_updated) VALUES ('1801816010882822191','649330b6-c2d7-4edc-be8e-8a54df9eb385','1608640485597585408', '{"mode":"standalone","master":"master","url":"localhost:6379","password":"password4redis"}', 25, 0, '2022-05-25 18:02:53.000', '2022-05-25 18:02:53.000') ON CONFLICT DO NOTHING;
INSERT INTO namespace_plugin_rel (id, namespace_id, plugin_id, config, sort, enabled, date_created, date_updated) VALUES ('1801816010882822192','649330b6-c2d7-4edc-be8e-8a54df9eb385','1610902946579136512', NULL, 416, 0, '2022-05-25 18:02:53.000', '2022-05-25 18:02:53.000') ON CONFLICT DO NOTHING;
INSERT INTO namespace_plugin_rel (id, namespace_id, plugin_id, config, sort, enabled, date_created, date_updated) VALUES ('1801816010882822193','649330b6-c2d7-4edc-be8e-8a54df9eb385','1610902946579136513', NULL, 190, 0, '2022-05-25 18:02:53.000', '2022-05-25 18:02:53.000') ON CONFLICT DO NOTHING;
INSERT INTO namespace_plugin_rel (id, namespace_id, plugin_id, config, sort, enabled, date_created, date_updated) VALUES ('1801816010882822194','649330b6-c2d7-4edc-be8e-8a54df9eb385','1610902946579136514', NULL, 190, 0, '2022-05-25 18:02:53.000', '2022-05-25 18:02:53.000') ON CONFLICT DO NOTHING;
INSERT INTO namespace_plugin_rel (id, namespace_id, plugin_id, config, sort, enabled, date_created, date_updated) VALUES ('1801816010882822195','649330b6-c2d7-4edc-be8e-8a54df9eb385','1610902946579136515', NULL, 190, 0, '2022-05-25 18:02:53.000', '2022-05-25 18:02:53.000') ON CONFLICT DO NOTHING;