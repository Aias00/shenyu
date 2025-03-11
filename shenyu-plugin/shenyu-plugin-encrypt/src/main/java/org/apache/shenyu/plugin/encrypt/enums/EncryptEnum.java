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

package org.apache.shenyu.plugin.encrypt.enums;


/**
 * 加密枚举类.
 *
 * @since 2022-12-15 10:21
 */
public enum EncryptEnum {
    /**
     * des算法.
     */
    DES("des", "des算法", 1),
    /**
     * sm4算法.
     */
    SM4("sm4", "sm4算法", 1),
    /**
     * rsa算法.
     */
    RSA("rsa", "rsa算法", 0),
    /**
     * sm2算法.
     */
    SM2("sm2", "sm2算法", 0);
    /**
     * code码.
     */
    private final String code;
    /**
     * 描述.
     */
    private final String desc;
    /**
     * 是否对称加密 1对称加密  0非对称加密.
     */
    private final Integer flag;


    EncryptEnum(final String code, final String desc, final Integer flag) {
        this.code = code;
        this.desc = desc;
        this.flag = flag;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public Integer getFlag() {
        return flag;
    }
}
