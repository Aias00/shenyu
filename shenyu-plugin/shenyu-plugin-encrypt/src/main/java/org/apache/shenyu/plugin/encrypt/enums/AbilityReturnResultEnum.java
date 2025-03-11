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
 * 能力模块响应体枚举.
 *
 * @since 2022/10/11 15:17
 */
public enum AbilityReturnResultEnum {

    /**
     * 参数格式错误.
     */
    PARAM_TYPE_ERROR_FORMATTER(3102, "入参%s类型错误,需要类型为%s");
    /**
     * code.
     */
    private final Integer code;
    /**
     * msg.
     */
    private final String msg;

    AbilityReturnResultEnum(final Integer code, final String msg) {
        this.code = code;
        this.msg = msg;
    }

    /**
     * getCode .
     *
     * @return code
     */
    public Integer getCode() {
        return code;
    }

    /**
     * getMsg .
     *
     * @return msg
     */
    public String getMsg() {
        return msg;
    }
}
