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

-- Read-only preflight for the internal 2.7.0 -> official 2.7.2 upgrade.
-- Run against a backup database first. This file does not perform the migration.
-- Keep Admin stopped when the separately reviewed migration is eventually applied.

SELECT DATABASE() AS current_database, VERSION() AS database_version;

-- Inspect both legacy and target schema fields; absence is expected before migration.
SELECT table_name, column_name, column_type
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND ((table_name IN ('selector', 'rule') AND column_name IN ('loged', 'logged'))
    OR (table_name = 'dashboard_user' AND column_name = 'token_version')
    OR (table_name = 'instance_info' AND column_name = 'last_heart_beat_time')
    OR (table_name = 'mock_request_record' AND column_name = 'header'))
ORDER BY table_name, column_name;

SELECT table_name
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND table_name IN ('registry_config', 'instance_info', 'app_auth_request', 'registration_fencing_target')
ORDER BY table_name;

-- These primary keys have different meanings in internal and upstream seed scripts.
-- INTERNAL means the known internal row still occupies the conflicting upstream ID.
-- OTHER requires inspecting the row before choosing an ID mapping.

SELECT expected.id, expected.internal_plugin_id, actual.plugin_id AS actual_plugin_id,
       expected.internal_field, actual.field AS actual_field,
       CASE WHEN actual.id IS NULL THEN 'MISSING'
            WHEN actual.plugin_id = expected.internal_plugin_id AND actual.field = expected.internal_field THEN 'INTERNAL'
            ELSE 'OTHER' END AS row_state
FROM (
    SELECT '1722804548510507032' AS id, '1594532339244625920' AS internal_plugin_id, 'mode' AS internal_field
    UNION ALL
    SELECT '1722804548510507033' AS id, '1594532339244625920' AS internal_plugin_id, 'database' AS internal_field
    UNION ALL
    SELECT '1722804548510507034' AS id, '1594532339244625920' AS internal_plugin_id, 'url' AS internal_field
    UNION ALL
    SELECT '1722804548510507036' AS id, '1594532339244625920' AS internal_plugin_id, 'maxIdle' AS internal_field
    UNION ALL
    SELECT '1722804548510507035' AS id, '1594532339244625920' AS internal_plugin_id, 'password' AS internal_field
    UNION ALL
    SELECT '1722804548510507037' AS id, '1594532339244625920' AS internal_plugin_id, 'minIdle' AS internal_field
    UNION ALL
    SELECT '1722804548510507038' AS id, '1594532339244625920' AS internal_plugin_id, 'maxActive' AS internal_field
    UNION ALL
    SELECT '1722804548510507041' AS id, '1608640485597585408' AS internal_plugin_id, 'database' AS internal_field
    UNION ALL
    SELECT '1722804548510507042' AS id, '1608640485597585408' AS internal_plugin_id, 'master' AS internal_field
    UNION ALL
    SELECT '1722804548510507043' AS id, '1608640485597585408' AS internal_plugin_id, 'mode' AS internal_field
    UNION ALL
    SELECT '1722804548510507044' AS id, '1608640485597585408' AS internal_plugin_id, 'url' AS internal_field
    UNION ALL
    SELECT '1722804548510507045' AS id, '1608640485597585408' AS internal_plugin_id, 'password' AS internal_field
    UNION ALL
    SELECT '1722804548510507046' AS id, '1608640485597585408' AS internal_plugin_id, 'maxIdle' AS internal_field
    UNION ALL
    SELECT '1722804548510507047' AS id, '1608640485597585408' AS internal_plugin_id, 'minIdle' AS internal_field
    UNION ALL
    SELECT '1722804548510507048' AS id, '1608640485597585408' AS internal_plugin_id, 'maxActive' AS internal_field
    UNION ALL
    SELECT '1722804548510507051' AS id, '1635193768842543115' AS internal_plugin_id, 'tokenName' AS internal_field
    UNION ALL
    SELECT '1722804548510507052' AS id, '1635193768842543115' AS internal_plugin_id, 'tokenCacheKeyPrefix' AS internal_field
    UNION ALL
    SELECT '1722804548510507053' AS id, '1635193768842543115' AS internal_plugin_id, 'infoKeyName' AS internal_field
    UNION ALL
    SELECT '1722804548510507054' AS id, '1635193768842543115' AS internal_plugin_id, 'database' AS internal_field
    UNION ALL
    SELECT '1722804548510507055' AS id, '1635193768842543115' AS internal_plugin_id, 'master' AS internal_field
    UNION ALL
    SELECT '1722804548510507056' AS id, '1635193768842543115' AS internal_plugin_id, 'mode' AS internal_field
    UNION ALL
    SELECT '1722804548510507057' AS id, '1635193768842543115' AS internal_plugin_id, 'url' AS internal_field
) expected
LEFT JOIN plugin_handle actual ON actual.id = expected.id
ORDER BY expected.id;

SELECT expected.id, expected.internal_plugin_id, actual.plugin_id AS actual_plugin_id,
       CASE WHEN actual.id IS NULL THEN 'MISSING'
            WHEN actual.plugin_id = expected.internal_plugin_id THEN 'INTERNAL'
            ELSE 'OTHER' END AS row_state
FROM (
    SELECT '1801816010882822187' AS id, '1851223315614683136' AS internal_plugin_id
    UNION ALL
    SELECT '1801816010882822189' AS id, '1594532339244625920' AS internal_plugin_id
    UNION ALL
    SELECT '1801816010882822188' AS id, '1635193768842543115' AS internal_plugin_id
    UNION ALL
    SELECT '1801816010882822190' AS id, '1595299545754157056' AS internal_plugin_id
) expected
LEFT JOIN namespace_plugin_rel actual ON actual.id = expected.id
ORDER BY expected.id;

-- Existing data_permission duplicates must be assessed before creating the target unique index.
SELECT user_id, data_type, data_id, COUNT(*) AS duplicate_count
FROM data_permission
GROUP BY user_id, data_type, data_id
HAVING COUNT(*) > 1;
