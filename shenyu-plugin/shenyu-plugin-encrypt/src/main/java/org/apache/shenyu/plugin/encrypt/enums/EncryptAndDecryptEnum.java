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
 * 加密解密抛出异常枚举.
 *
 * @since : 2023/1/30 3:04 下午
 */
public enum EncryptAndDecryptEnum {

    /*应用方请求参数解密*/
    APPLIER_REQUEST_APPLIER_EMPTY_ERROR(1101, "应用方请求参数解密,未查询到应用方信息！"), APPLIER_REQUEST_SECRETKEY_EMPTY_ERROR(1102,
            "应用方请求参数解密,解密密钥不能为空！"), APPLIER_REQUEST_POST_ALL_PARAM_DECRYPT_ERROR(1105, "应用方POST"
            + "请求整体参数解密失败，请重新确认加密配置以及待解密内容是否正确！"), APPLIER_REQUEST_POST_PART_PARAM_DECRYPT_ERROR(1106, "应用方POST"
            + "请求部分字段参数解密失败，请重新确认加密配置以及待解密内容是否正确！"), APPLIER_REQUEST_GET_ALL_PARAM_DECRYPT_ERROR(1108, "应用方GET"
            + "请求整体参数解密失败，请重新确认加密配置以及待解密内容是否正确！"), APPLIER_REQUEST_GET_PART_PARAM_DECRYPT_ERROR(1109, "应用方GET"
            + "请求部分字段参数解密失败，请重新确认加密配置以及待解密内容是否正确！"), APPLIER_REQUEST_HEADER_ALL_PARAM_DECRYPT_ERROR(1111, "应用方HEADER"
            + "请求整体参数解密失败，请重新确认加密配置以及待解密内容是否正确！"), APPLIER_REQUEST_HEADER_PART_PARAM_DECRYPT_ERROR(1112, "应用方HEADER"
            + "请求部分字段参数解密失败，请重新确认加密配置以及待解密内容是否正确！"),

    /*应用方请求参数解密*/
    APPLIER_RESPONSE_APPLIER_EMPTY_ERROR(1115, "应用方响应参数加密,未查询到应用方信息！"), APPLIER_RESPONSE_SECRETKEY_EMPTY_ERROR(1116,
            "应用方响应参数解密,加密密钥不能为空！"), APPLIER_RESPONSE_POST_ALL_PARAM_DECRYPT_ERROR(1119, "应用方POST"
            + "响应体整体参数加密失败，请重新确认加密配置以及待加密内容是否正确！"), APPLIER_RESPONSE_POST_PART_PARAM_DECRYPT_ERROR(1120, "应用方POST"
            + "响应体部分字段参数加密失败，请重新确认加密配置以及待加密内容是否正确！"),

    APPLIER_CHECK_PARAM_DECRYPT_EMPTY_ERROR(1123, "系统监测到您不存在整体待解密参数，但是您开启了整体参数需要解密功能，请检查您的配置后重试！"),
    APPLIER_CHECK_PARAM_DECRYPT_ERROR(1124, "系统监测到您存在整体待解密参数，但是您未开启整体参数需要解密功能，请检查您的配置后重试！"),
    APPLIER_CHECK_PARAM_EXIST(1125, "请确认参数是否定义！");

    private final Integer code;
    private final String msg;

    EncryptAndDecryptEnum(final Integer code, final String msg) {
        this.code = code;
        this.msg = msg;
    }

    public Integer getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }
}
