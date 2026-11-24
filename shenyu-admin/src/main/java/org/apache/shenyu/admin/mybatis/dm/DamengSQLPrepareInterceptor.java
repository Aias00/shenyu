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

package org.apache.shenyu.admin.mybatis.dm;

import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Signature;
import org.apache.shenyu.admin.mybatis.oracle.OracleSQLPrepareInterceptor;

import java.sql.Connection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Oracle-family SQL shape with Dameng identifiers and preserved string literals.
 */
@Intercepts(@Signature(type = StatementHandler.class, method = "prepare", args = {Connection.class, Integer.class}))
public final class DamengSQLPrepareInterceptor extends OracleSQLPrepareInterceptor {

    private static final Pattern SQL_TOKENS = Pattern.compile("--[^\\r\\n]*|/\\*[\\s\\S]*?\\*/|'(?:''|[^'])*'|\"(?:\"\"|[^\"])*\""
            + "|`(?:``|[^`])*`|\\bcontext\\b|\\bresource\\b|\\btrue\\b|\\bfalse\\b", Pattern.CASE_INSENSITIVE);

    @Override
    protected String prepareDialectSql(final String sql) {
        Matcher matcher = SQL_TOKENS.matcher(sql);
        StringBuilder result = new StringBuilder();
        int offset = 0;
        while (matcher.find()) {
            result.append(sql.substring(offset, matcher.start()).toLowerCase(Locale.ROOT));
            result.append(normalizeToken(matcher.group()));
            offset = matcher.end();
        }
        return result.append(sql.substring(offset).toLowerCase(Locale.ROOT)).toString();
    }

    @Override
    protected String prepareIdentifiers(final String sql) {
        return sql;
    }

    private String normalizeToken(final String token) {
        String lower = token.toLowerCase(Locale.ROOT);
        if (token.startsWith("`")) {
            String name = lower.substring(1, lower.length() - 1).replace("``", "`");
            return List.of("resource", "context", "desc").contains(name) ? "\"" + name + "\"" : name;
        }
        if (List.of("context", "resource").contains(lower)) {
            return "\"" + lower + "\"";
        }
        if ("true".equals(lower)) {
            return "1";
        }
        if ("false".equals(lower)) {
            return "0";
        }
        return token;
    }
}
