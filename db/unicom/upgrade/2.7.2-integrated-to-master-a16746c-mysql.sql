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
-- Unless required by applicable law or agreed to in writing,
-- software distributed under the License is distributed on an
-- "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
-- KIND, either express or implied.  See the License for the
-- specific language governing permissions and limitations
-- under the License.

-- Incremental delta from the integrated official 2.7.2 deployment to
-- upstream master a16746cded4bb29e6dce2391fff3c4f69b4448fc.
-- The source database already has logged, token_version and registration fencing.
-- Back up the database and stop Admin writers before applying this file.
-- Do not rerun the complete upstream 2.7.2-upgrade-2.7.3 migration.

CREATE TABLE IF NOT EXISTS `agent_gateway_import` (
    `id` varchar(128) NOT NULL COMMENT 'primary key id',
    `rule_id` varchar(128) NOT NULL COMMENT 'target agent gateway rule id',
    `namespace_id` varchar(50) NOT NULL COMMENT 'namespace id',
    `manifest` mediumtext NOT NULL COMMENT 'per-source import ownership manifest',
    `date_created` timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT 'create time',
    `date_updated` timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT 'update time',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_agent_gateway_import_rule` (`rule_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='agent gateway openapi import ownership';

ALTER TABLE `rule` MODIFY COLUMN `handle` MEDIUMTEXT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci
    NULL DEFAULT NULL COMMENT 'processing logic (here for different plug-ins, there will be different fields to identify different processes, all data in JSON format is stored)';

ALTER TABLE `operation_record_log` MODIFY COLUMN `context` MEDIUMTEXT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci
    NOT NULL COMMENT 'log context';
