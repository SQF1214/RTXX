package com.goodyear.xiot.device.srv.web.frontend.snapshot;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;

@Data
public class FaultDetailQuery implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 快照开始时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    /**
     * 快照结束时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    /**
     * 子表数据点ID
     */
    private String dataPointId;
}