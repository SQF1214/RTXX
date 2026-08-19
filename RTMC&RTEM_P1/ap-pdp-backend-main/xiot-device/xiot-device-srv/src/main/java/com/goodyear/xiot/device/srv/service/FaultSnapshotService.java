package com.goodyear.xiot.device.srv.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.device.srv.entity.FaultSnapshot;
import com.goodyear.xiot.device.srv.web.frontend.snapshot.FaultDetailVo;
import com.goodyear.xiot.device.srv.web.frontend.snapshot.FaultSnapshotRequest;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.Map;


public interface FaultSnapshotService extends IService<FaultSnapshot> {
    /**
     * 根据故障快照ID和时间范围，迁移ES故障数据到新索引
     * @param snapshotId 快照主键ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @throws IOException 如果ES操作失败
     */
    void migrateFaultData(Long snapshotId, Date startTime, Date endTime) throws IOException;
    Long addSnapshotAndDetails(FaultSnapshotRequest request);
    void syncData(Long snapshotId) throws IOException;
    /**
     * 核心业务逻辑：根据主表ID自动查询子表所有dataPointId并查询ES数据
     * @param snapshotId 快照主键ID
     * @return ES数据列表
     * @throws IOException 如果ES操作失败
     */
    List<FaultDetailVo> queryDataBySnapshotId(Long snapshotId) throws IOException;
    List<FaultDetailVo> queryDataForSingleDataPoint(Long snapshotId, String dataPointId) throws IOException;

    List<FaultDetailVo> getDataById(String dataPointId,Date startTime, Date endTime) throws IOException;

    FaultSnapshotRequest updateSnapshotAndDetails(FaultSnapshotRequest request);
}