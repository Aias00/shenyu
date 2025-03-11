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

package org.apache.shenyu.plugin.encrypt.vo;


import java.io.Serializable;
import java.util.List;

/**
 * post-body类型参数使用.
 * @since  2022-12-20 14:45
 */
public class ApplierEncryptConfigPostJsonVo implements Serializable {

    /**
     * 参数名称.
     */
    private String name;

    /**
     * 映射路径（参数映射支持post-json映射post-json、post-form、header、get。或者get映射post-json、post-form、header、get。 使用名称路径映射。[0(标识参数位置),1(父参数),...(子参数)]，映射form、header、get [0(标识参数位置),1(映射参数名称)]）.
     */
    private String[] mappingPath;

    /**
     * 是否展开，（仅供前端使用）.
     */
    private Boolean showIcon;

    /**
     * 参数类型(string、integer、long、boolean、object、array).
     */
    private String paramValueType;

    /**
     * 参数子集.
     */
    private List<ApplierEncryptConfigPostJsonVo> childList;


    public String getName() {
        return name;
    }

    public void setName(final String name) {
        this.name = name;
    }

    public String[] getMappingPath() {
        return mappingPath;
    }

    public void setMappingPath(final String[] mappingPath) {
        this.mappingPath = mappingPath;
    }

    public Boolean getShowIcon() {
        return showIcon;
    }

    public void setShowIcon(final Boolean showIcon) {
        this.showIcon = showIcon;
    }

    public String getParamValueType() {
        return paramValueType;
    }

    public void setParamValueType(final String paramValueType) {
        this.paramValueType = paramValueType;
    }

    public List<ApplierEncryptConfigPostJsonVo> getChildList() {
        return childList;
    }

    public void setChildList(final List<ApplierEncryptConfigPostJsonVo> childList) {
        this.childList = childList;
    }
}
