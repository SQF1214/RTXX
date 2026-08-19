package com.goodyear.xiot.device.srv.web.frontend.snapshot;

import lombok.Data;

/**
 * 故障快照查询请求体
 */
@Data
public class FaultSnapshotQuery {

    private Integer pageNum = 1;

    private Integer pageSize = 10;
    private Long snapshotId;
    private String area;
    private String snapshotName;

    private Integer snapshotType;
    private String equipmentName;

    private String sensorId;

    private String dataPointId;

    private String subPartName;

    private String equipmentPartName;
}