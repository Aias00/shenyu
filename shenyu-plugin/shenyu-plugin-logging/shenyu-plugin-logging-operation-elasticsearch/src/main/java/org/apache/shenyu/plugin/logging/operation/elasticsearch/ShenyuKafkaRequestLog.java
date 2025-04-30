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
 * shenyu gateway access log.
 */
public class ShenyuKafkaRequestLog extends ShenyuRequestLog {
    /**
     * 用户id
     */
    private String USER_ID;
    /**
     * 用户名称
     */
    private String USER_NAME;
    /**
     * 用户名
     */
    private String ACCOUNT;
    /**
     * 所属机构ID
     */
    private String DEPT_ID;
    /**
     * 所属机构名称
     */
    private String DEPT_NAME;
    /**
     * IP地址
     */
    private String IP_ADDRESS;
    /**
     * 操作时间
     */
    private String OPERATIONS_DATE;
    /**
     * 入参
     */
    private String OPERATIONS_IN;
    /**
     * 出参
     */
    private String OPERATIONS_OUT;
    /**
     * 浏览器信息
     */
    private String BROWSERINFO;
    /**
     * 操作系统信息
     */
    private String OSINFO;
    /**
     * 操作时间
     */
    private String OPERATIONS_TIME;
    /**
     * 操作url
     */
    private String OPERATIONS_URL;
    /**
     * 功能操作类型
     */
    private String OPERATIONS_TYPE;
    /**
     * 功能模块
     */
    private String OPERATIONS_MODEL;
    /**
     * 操作描述
     */
    private String OPERATIONS_DESC;
    /**
     * 功能名称
     */
    private String OPERATIONS_NAME;
    /**
     * 系统操作类型
     */
    private String OPERATIONS_ACTION;
    /**
     * 操作结果
     */
    private String OPERATIONS_RESULT;
    
    private String OPERATIONS_DATASOURCEES;
    
    private String ACCESS_DB_IP;
    
    private String ACCESS_DB_PORT;
    
    private String ACCESS_DB_DBNAME;
    
    private String ACCESS_DB_DBUSER;
    
    public String getUSER_ID() {
        return USER_ID;
    }
    
    public void setUSER_ID(final String USER_ID) {
        this.USER_ID = USER_ID;
    }
    
    public String getUSER_NAME() {
        return USER_NAME;
    }
    
    public void setUSER_NAME(final String USER_NAME) {
        this.USER_NAME = USER_NAME;
    }
    
    public String getACCOUNT() {
        return ACCOUNT;
    }
    
    public void setACCOUNT(final String ACCOUNT) {
        this.ACCOUNT = ACCOUNT;
    }
    
    public String getDEPT_ID() {
        return DEPT_ID;
    }
    
    public void setDEPT_ID(final String DEPT_ID) {
        this.DEPT_ID = DEPT_ID;
    }
    
    public String getDEPT_NAME() {
        return DEPT_NAME;
    }
    
    public void setDEPT_NAME(final String DEPT_NAME) {
        this.DEPT_NAME = DEPT_NAME;
    }
    
    public String getIP_ADDRESS() {
        return IP_ADDRESS;
    }
    
    public void setIP_ADDRESS(final String IP_ADDRESS) {
        this.IP_ADDRESS = IP_ADDRESS;
    }
    
    public String getOPERATIONS_DATE() {
        return OPERATIONS_DATE;
    }
    
    public void setOPERATIONS_DATE(final String OPERATIONS_DATE) {
        this.OPERATIONS_DATE = OPERATIONS_DATE;
    }
    
    public String getOPERATIONS_IN() {
        return OPERATIONS_IN;
    }
    
    public void setOPERATIONS_IN(final String OPERATIONS_IN) {
        this.OPERATIONS_IN = OPERATIONS_IN;
    }
    
    public String getOPERATIONS_OUT() {
        return OPERATIONS_OUT;
    }
    
    public void setOPERATIONS_OUT(final String OPERATIONS_OUT) {
        this.OPERATIONS_OUT = OPERATIONS_OUT;
    }
    
    public String getBROWSERINFO() {
        return BROWSERINFO;
    }
    
    public void setBROWSERINFO(final String BROWSERINFO) {
        this.BROWSERINFO = BROWSERINFO;
    }
    
    public String getOSINFO() {
        return OSINFO;
    }
    
    public void setOSINFO(final String OSINFO) {
        this.OSINFO = OSINFO;
    }
    
    public String getOPERATIONS_TIME() {
        return OPERATIONS_TIME;
    }
    
    public void setOPERATIONS_TIME(final String OPERATIONS_TIME) {
        this.OPERATIONS_TIME = OPERATIONS_TIME;
    }
    
    public String getOPERATIONS_URL() {
        return OPERATIONS_URL;
    }
    
    public void setOPERATIONS_URL(final String OPERATIONS_URL) {
        this.OPERATIONS_URL = OPERATIONS_URL;
    }
    
    public String getOPERATIONS_TYPE() {
        return OPERATIONS_TYPE;
    }
    
    public void setOPERATIONS_TYPE(final String OPERATIONS_TYPE) {
        this.OPERATIONS_TYPE = OPERATIONS_TYPE;
    }
    
    public String getOPERATIONS_MODEL() {
        return OPERATIONS_MODEL;
    }
    
    public void setOPERATIONS_MODEL(final String OPERATIONS_MODEL) {
        this.OPERATIONS_MODEL = OPERATIONS_MODEL;
    }
    
    public String getOPERATIONS_DESC() {
        return OPERATIONS_DESC;
    }
    
    public void setOPERATIONS_DESC(final String OPERATIONS_DESC) {
        this.OPERATIONS_DESC = OPERATIONS_DESC;
    }
    
    public String getOPERATIONS_NAME() {
        return OPERATIONS_NAME;
    }
    
    public void setOPERATIONS_NAME(final String OPERATIONS_NAME) {
        this.OPERATIONS_NAME = OPERATIONS_NAME;
    }
    
    public String getOPERATIONS_ACTION() {
        return OPERATIONS_ACTION;
    }
    
    public void setOPERATIONS_ACTION(final String OPERATIONS_ACTION) {
        this.OPERATIONS_ACTION = OPERATIONS_ACTION;
    }
    
    public String getOPERATIONS_RESULT() {
        return OPERATIONS_RESULT;
    }
    
    public void setOPERATIONS_RESULT(final String OPERATIONS_RESULT) {
        this.OPERATIONS_RESULT = OPERATIONS_RESULT;
    }
    
    public String getOPERATIONS_DATASOURCEES() {
        return OPERATIONS_DATASOURCEES;
    }
    
    public void setOPERATIONS_DATASOURCEES(final String OPERATIONS_DATASOURCEES) {
        this.OPERATIONS_DATASOURCEES = OPERATIONS_DATASOURCEES;
    }
    
    public String getACCESS_DB_IP() {
        return ACCESS_DB_IP;
    }
    
    public void setACCESS_DB_IP(final String ACCESS_DB_IP) {
        this.ACCESS_DB_IP = ACCESS_DB_IP;
    }
    
    public String getACCESS_DB_PORT() {
        return ACCESS_DB_PORT;
    }
    
    public void setACCESS_DB_PORT(final String ACCESS_DB_PORT) {
        this.ACCESS_DB_PORT = ACCESS_DB_PORT;
    }
    
    public String getACCESS_DB_DBNAME() {
        return ACCESS_DB_DBNAME;
    }
    
    public void setACCESS_DB_DBNAME(final String ACCESS_DB_DBNAME) {
        this.ACCESS_DB_DBNAME = ACCESS_DB_DBNAME;
    }
    
    public String getACCESS_DB_DBUSER() {
        return ACCESS_DB_DBUSER;
    }
    
    public void setACCESS_DB_DBUSER(final String ACCESS_DB_DBUSER) {
        this.ACCESS_DB_DBUSER = ACCESS_DB_DBUSER;
    }
}
