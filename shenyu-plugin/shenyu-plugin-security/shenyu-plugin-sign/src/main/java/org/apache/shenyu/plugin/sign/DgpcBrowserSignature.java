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

package org.apache.shenyu.plugin.sign;

import org.apache.shenyu.common.constant.Constants;
import org.apache.shenyu.common.utils.DigestUtils;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

final class DgpcBrowserSignature {

    private static final Pattern PATH = Pattern.compile(
            "/dgpc/(?:datasource/info/-?[0-9]+|user/(?:page|inner/page|(?:inner/user/)?-?[0-9]+)"
                    + "|log/login/(?:page|-?[0-9]+))/?");

    private static final Pattern PUBLIC_KEY = Pattern.compile("04[0-9a-fA-F]{128}");

    private static final Pattern TIMESTAMP = Pattern.compile("[0-9]{13}");

    private static final Pattern SIGNATURE = Pattern.compile("[0-9a-fA-F]{32}");

    private static final String CLIENT_KEY = "expos_admin_secret_tdrs_2024_eCrAY4eA#@3L";

    private static final long MAX_AGE_MILLIS = 300_000L;

    private static final long MAX_FUTURE_MILLIS = 30_000L;

    private DgpcBrowserSignature() {
    }

    static boolean applies(final ServerHttpRequest request, final String ruleName) {
        String path = request.getURI().getRawPath();
        boolean legacyRule = "dgpc-datasource-info".equals(ruleName);
        // This rule is attached to method- and path-specific selectors in Admin.
        boolean frontendRule = "dgpc-browser-json".equals(ruleName) && path.startsWith("/dgpc/");
        return (legacyRule || frontendRule)
                && !request.getHeaders().containsKey(Constants.VERSION)
                && !request.getHeaders().containsKey(Constants.APP_KEY)
                && !request.getHeaders().containsKey(Constants.SHENYU_AUTHORIZATION)
                && "expos_admin".equals(request.getHeaders().getFirst("clientId"));
    }

    static boolean verify(final ServerHttpRequest request, final long now) {
        return verify(request, CLIENT_KEY, now);
    }

    static boolean verify(final ServerHttpRequest request, final String clientKey, final long now) {
        String ephKey = request.getHeaders().getFirst("ephKey");
        String timestamp = request.getHeaders().getFirst(Constants.TIMESTAMP);
        String signature = request.getHeaders().getFirst(Constants.SIGN);
        if (Objects.isNull(clientKey) || clientKey.isBlank() || Objects.isNull(ephKey) || Objects.isNull(timestamp) || Objects.isNull(signature)
                || !PUBLIC_KEY.matcher(ephKey).matches() || !TIMESTAMP.matcher(timestamp).matches()
                || !SIGNATURE.matcher(signature).matches()) {
            return false;
        }
        long signedAt = Long.parseLong(timestamp);
        if (signedAt < now - MAX_AGE_MILLIS || signedAt > now + MAX_FUTURE_MILLIS) {
            return false;
        }
        // The browser can reproduce this digest. The upstream session and resource checks still apply.
        String message = "clientId=expos_admin&timestamp=" + timestamp + "&clientSecret=" + clientKey + "&ephKey=" + ephKey;
        return MessageDigest.isEqual(DigestUtils.md5Hex(message).getBytes(StandardCharsets.US_ASCII),
                signature.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII));
    }
}
