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
