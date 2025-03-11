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

package org.apache.shenyu.plugin.encrypt.constant;

/**
 * server-constant.
 *
 * @since : 2023/1/29 9:54
 */
public interface EncryptConstant {

    /**
     * objecte类型.
     */
    String OBJECT_TYPE = "object";

    /**
     * array类型.
     */
    String ARRAY_TYPE = "array";

    /**
     * 响应体结果.
     */
    String ENC_RESULT = "encResult";

    /**
     * query类型.
     */
    String QUERY_TYPE = "query";

    /**
     * header类型.
     */
    String HEADER_TYPE = "header";

    /**
     * error类型.
     */
    String ERROR_TYPE = "errorInfo-";

    /**
     * error类型.
     */
    String ERROR_SIMPLE_TYPE = "errorInfo";

    /**
     * 字段失败提示字段.
     */
    String ERROR_MESSAGE = "字段解密失败！";

    /**
     * encParam常量字段.
     */
    String ENC_PARAM_TYPE = "encParam";

    /**
     * 加密失败提示语.
     */
    String ENCRYPT_ERROR_MESSAGE = "应用方POST响应体部分字段参数加密失败，请重新确认待加密内容是否正确！";

    default void name() {
    }

}
