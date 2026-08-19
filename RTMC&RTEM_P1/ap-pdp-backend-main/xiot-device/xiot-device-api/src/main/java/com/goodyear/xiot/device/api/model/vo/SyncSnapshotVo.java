package com.goodyear.xiot.device.api.model.vo;


import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

@Data
public class SyncSnapshotVo implements Serializable {
    private static final long serialVersionUID = 1L;

    // 主表信息
    private String snapshotName;
    private Integer snapshotType;
    private Date startTime;
    private Date endTime;
    private String remark;
    private Long alarmLogId;

    // 子表信息列表
    private List<SyncDetailDto> details;

    @Data
    public static class SyncDetailDto implements Serializable {
        private static final long serialVersionUID = 1L;
        private String subPartId;
        private String sensorId;
        private String dataPointId;
        private Long alarmConId;
    }
}