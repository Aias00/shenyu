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

package com.cubigdata.expos.admin.common.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.io.Serializable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 登录用户信息DTO.
 *
 * @version 1.0
 * @since 2021/10/24
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserDetailsDTO implements Serializable {
    
    private static final long serialVersionUID = -6254993404604422935L;
    
    /**
     * 用户ID.
     */
    private Long id;
    
    /**
     * 用户姓名.
     */
    private String username;
    
    /**
     * 用户类型（0-普通用户 1-租户管理员 2-超级管理员（管理租户）3-产品配置管理员）.
     */
    private Integer userType;
    
    /**
     * 租户ID.
     */
    private Long tenantId;
    
    /**
     * 租户名称.
     */
    private String tenantName;
    
    /**
     * 机构ID.
     */
    private Long deptId;
    
    /**
     * 用户多个机构的ID列表.
     */
    private List<Long> deptIds;
    
    /**
     * 机构名称.
     */
    private String deptName;
    
    /**
     * 地区.
     */
    private String areaCode;
    
    /**
     * 用户账号.
     */
    private String account;
    
    /**
     * 手机.
     */
    private String phone;
    
    /**
     * 邮箱.
     */
    private String email;
    
    /**
     * 角色类型.
     */
    private Set<Integer> roleTypeSet = new HashSet<>();
    
    /**
     * 角色名称列表.
     */
    private Set<String> roleNameSet = new HashSet<>();
    
    /**
     * 角色ID列表.
     */
    private Set<Long> roleIdSet = new HashSet<>();
    
    /**
     * 接口权限列表.
     */
    private Set<String> permissions = new HashSet<>();
    
    /**
     * 扩展字段.
     */
    private Map<String, Object> ext = new HashMap<>();
    
    @Override
    public String toString() {
        return "{" + "id=" + id + ", username='" + username + '\'' + ", account='" + account + '\'' + '\'' + ", phone='" + phone
                + '\'' + ", email='" + email + '}';
    }
}
