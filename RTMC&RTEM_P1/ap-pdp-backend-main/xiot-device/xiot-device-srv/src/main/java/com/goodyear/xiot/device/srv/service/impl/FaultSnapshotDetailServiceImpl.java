package com.goodyear.xiot.device.srv.service.impl;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.FaultSnapshotDetail;
import com.goodyear.xiot.device.srv.mapper.FaultSnapshotDetailMapper;
import com.goodyear.xiot.device.srv.service.FaultSnapshotDetailService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(rollbackFor = Exception.class)
public class FaultSnapshotDetailServiceImpl extends ServiceImpl<FaultSnapshotDetailMapper, FaultSnapshotDetail> implements FaultSnapshotDetailService {
}
