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

import org.apache.commons.codec.digest.HmacUtils;
import org.apache.shenyu.common.constant.Constants;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.web.server.ServerWebExchange;

import java.util.Objects;
import java.util.regex.Pattern;

/** Authenticate this gateway hop after successful application signature verification. */
final class TenantTokenProof {

    private static final String HEADER = "X-Dgpc-Tenant-Issuer-Proof";

    private static final Pattern PATH = Pattern.compile("/dgpc/security/getTokenByTenant/[0-9]{1,19}");

    private TenantTokenProof() {
    }

    static ServerWebExchange attach(final ServerWebExchange exchange) {
        HttpHeaders headers = exchange.getRequest().getHeaders();
        String key = System.getenv("DGPC_V01_GATEWAY_SECRET");
        String issuer = System.getenv("DGPC_V01_APP_KEY");
        String timestamp = headers.getFirst(Constants.TIMESTAMP);
        String path = exchange.getRequest().getURI().getRawPath();
        String proof = null;
        if (Objects.nonNull(key) && key.length() >= 64 && Objects.nonNull(issuer) && issuer.equals(headers.getFirst(Constants.APP_KEY))
                && "1.0.0".equals(headers.getFirst(Constants.VERSION)) && HttpMethod.GET.equals(exchange.getRequest().getMethod())
                && PATH.matcher(path).matches() && Objects.nonNull(timestamp) && timestamp.matches("[0-9]{13}")) {
            proof = new HmacUtils("HmacSHA256", key).hmacHex("GET\n" + path + "\n" + issuer + "\n" + timestamp);
        }
        final String verifiedProof = proof;
        return exchange.mutate().request(builder -> builder.headers(outgoing -> {
            outgoing.remove(HEADER);
            if (Objects.nonNull(verifiedProof)) {
                outgoing.set(HEADER, verifiedProof);
            }
        })).build();
    }
}
