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

package org.apache.shenyu.plugin.logging.operation.elasticsearch;

import org.apache.shenyu.plugin.logging.common.entity.ShenyuRequestLog;

/**
 * operation log.
 */
public class OperationLog extends ShenyuRequestLog {
    
    private String moduleCode;
    
    private String method;
    
    private String opType;
    
    private String opContent;
    
    private String moduleName;
    
    private String title;
    
    private String uri;
    
    private String menuCode;
    
    private String userName;
    
    private String userId;
    
    private String deptId;
    
    private String tenantId;
    
    public String getModuleCode() {
        return moduleCode;
    }
    
    public void setModuleCode(final String moduleCode) {
        this.moduleCode = moduleCode;
    }
    
    @Override
    public String getMethod() {
        return method;
    }
    
    @Override
    public void setMethod(final String method) {
        this.method = method;
    }
    
    public String getOpType() {
        return opType;
    }
    
    public void setOpType(final String opType) {
        this.opType = opType;
    }
    
    public String getOpContent() {
        return opContent;
    }
    
    public void setOpContent(final String opContent) {
        this.opContent = opContent;
    }
    
    public String getModuleName() {
        return moduleName;
    }
    
    public void setModuleName(final String moduleName) {
        this.moduleName = moduleName;
    }
    
    public String getTitle() {
        return title;
    }
    
    public void setTitle(final String title) {
        this.title = title;
    }
    
    public String getUri() {
        return uri;
    }
    
    public void setUri(final String uri) {
        this.uri = uri;
    }
    
    public String getMenuCode() {
        return menuCode;
    }
    
    public void setMenuCode(final String menuCode) {
        this.menuCode = menuCode;
    }
    
    public String getUserName() {
        return userName;
    }
    
    public void setUserName(final String userName) {
        this.userName = userName;
    }
    
    public String getUserId() {
        return userId;
    }
    
    public void setUserId(final String userId) {
        this.userId = userId;
    }
    
    public String getDeptId() {
        return deptId;
    }
    
    public void setDeptId(final String deptId) {
        this.deptId = deptId;
    }
    
    public String getTenantId() {
        return tenantId;
    }
    
    public void setTenantId(final String tenantId) {
        this.tenantId = tenantId;
    }
}
