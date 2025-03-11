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

package org.apache.shenyu.plugin.encrypt.dto;

import java.io.Serializable;

/**
 * Basic information of application key (encryption interface field configuration).
 */
public class ApplierServerEncryptConfig implements Serializable {

    /**
     * 应用方id.
     */
    private String appKey;


    /**
     * 服务请求路径.
     */
    private String serverPath;

    /**
     * 服务是否开启加密，0:不开启， 1:开启加密.
     */
    private Integer isEncrypt;

    /**
     * 请求加密是否开启加密，0:不开启， 1:开启加密.
     */
    private Integer requestIsEncrypt;

    /**
     * 入参整体是否加密，0：不加密，1：加密.
     */
    private Integer allParamEncrypt;

    /**
     * query单个参数加密配置。例：["$query,parama","$query,paramb"].
     */
    private String paramQueryConfig;

    /**
     * header单个参数加密配置。例：["$header,parama","$header,paramb"].
     */
    private String paramHeaderConfig;

    /**
     * form单个参数加密配置。例：["$form,parama","$query,paramb"].
     */
    private String paramFormConfig;

    /**
     * body单个参数加密配置。例：["$body,root,parama","$body,root,paramb,paramb"].
     */
    private String paramBodyConfig;

    /**
     * 返回加密是否开启加密，0:不开启， 1:开启加密.
     */
    private Integer responseIsEncrypt;

    /**
     * 出参整体加密，0：不加密，1：加密.
     */
    private Integer allResponseEncrypt;

    /**
     * 出参header加密配置。例：["$header,parama","$header,paramb"].
     */
    private String responseHeaderConfig;

    /**
     * 出参body加密配置。例：["$body,root,parama","$body,root,paramb,paramb"].
     */
    private String responseBodyConfig;

    public String getAppKey() {
        return appKey;
    }

    public void setAppKey(final String appKey) {
        this.appKey = appKey;
    }

    public String getServerPath() {
        return serverPath;
    }

    public void setServerPath(final String serverPath) {
        this.serverPath = serverPath;
    }

    public Integer getIsEncrypt() {
        return isEncrypt;
    }

    public void setIsEncrypt(final Integer isEncrypt) {
        this.isEncrypt = isEncrypt;
    }

    public Integer getRequestIsEncrypt() {
        return requestIsEncrypt;
    }

    public void setRequestIsEncrypt(final Integer requestIsEncrypt) {
        this.requestIsEncrypt = requestIsEncrypt;
    }

    public Integer getAllParamEncrypt() {
        return allParamEncrypt;
    }

    public void setAllParamEncrypt(final Integer allParamEncrypt) {
        this.allParamEncrypt = allParamEncrypt;
    }

    public String getParamQueryConfig() {
        return paramQueryConfig;
    }

    public void setParamQueryConfig(final String paramQueryConfig) {
        this.paramQueryConfig = paramQueryConfig;
    }

    public String getParamHeaderConfig() {
        return paramHeaderConfig;
    }

    public void setParamHeaderConfig(final String paramHeaderConfig) {
        this.paramHeaderConfig = paramHeaderConfig;
    }

    public String getParamFormConfig() {
        return paramFormConfig;
    }

    public void setParamFormConfig(final String paramFormConfig) {
        this.paramFormConfig = paramFormConfig;
    }

    public String getParamBodyConfig() {
        return paramBodyConfig;
    }

    public void setParamBodyConfig(final String paramBodyConfig) {
        this.paramBodyConfig = paramBodyConfig;
    }

    public Integer getResponseIsEncrypt() {
        return responseIsEncrypt;
    }

    public void setResponseIsEncrypt(final Integer responseIsEncrypt) {
        this.responseIsEncrypt = responseIsEncrypt;
    }

    public Integer getAllResponseEncrypt() {
        return allResponseEncrypt;
    }

    public void setAllResponseEncrypt(final Integer allResponseEncrypt) {
        this.allResponseEncrypt = allResponseEncrypt;
    }

    public String getResponseHeaderConfig() {
        return responseHeaderConfig;
    }

    public void setResponseHeaderConfig(final String responseHeaderConfig) {
        this.responseHeaderConfig = responseHeaderConfig;
    }

    public String getResponseBodyConfig() {
        return responseBodyConfig;
    }

    public void setResponseBodyConfig(final String responseBodyConfig) {
        this.responseBodyConfig = responseBodyConfig;
    }
}
