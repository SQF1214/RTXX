package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.device.srv.entity.FaultSnapshot;
import org.apache.ibatis.annotations.Mapper;

/**
 * 故障快照 Mapper 接口
 */
@Mapper
public interface FaultSnapshotMapper extends BaseMapper<FaultSnapshot> {


}