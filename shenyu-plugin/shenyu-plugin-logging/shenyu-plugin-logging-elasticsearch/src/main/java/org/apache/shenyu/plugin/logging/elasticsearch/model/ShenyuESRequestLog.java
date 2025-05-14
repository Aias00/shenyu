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

package org.apache.shenyu.plugin.logging.elasticsearch.model;

import org.apache.shenyu.plugin.logging.common.entity.ShenyuRequestLog;

import java.util.Date;

public class ShenyuESRequestLog extends ShenyuRequestLog {
    
    private Date timestamp;
    /**
     * get the timestamp.
     *
     * @return the timestamp
     */

    public Date getTimestamp() {
        return timestamp;
    }
    
    /**
     * set the timestamp.
     *
     * @param timestamp the timestamp
     */
    public void setTimestamp(final Date timestamp) {
        this.timestamp = timestamp;
    }
}
