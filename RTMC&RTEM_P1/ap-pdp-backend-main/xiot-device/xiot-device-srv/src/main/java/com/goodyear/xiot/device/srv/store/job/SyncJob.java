package com.goodyear.xiot.device.srv.store.job;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.goodyear.xiot.device.srv.entity.FaultSnapshot;
import com.goodyear.xiot.device.srv.entity.FaultSnapshotDetail;
import com.goodyear.xiot.device.srv.service.FaultSnapshotDetailService;
import com.goodyear.xiot.device.srv.service.FaultSnapshotService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

@Component
@Slf4j
public class SyncJob {
    @Autowired //NOSONAR
    private FaultSnapshotService faultSnapshotService;
    @Scheduled(cron = "0 * * * * ? ")
    public void syncJob() throws IOException {
        List<FaultSnapshot> list = faultSnapshotService.list(
                Wrappers.<FaultSnapshot>lambdaQuery()
                        .ne(FaultSnapshot::getSyncType, "2")
                        .or()
                        .isNull(FaultSnapshot::getSyncType)
                        .notLike(FaultSnapshot::getSnapshotName, "%震动%")
                        .notLike(FaultSnapshot::getSnapshotName, "%SKU%")
        );
        if (!list.isEmpty()) {
            for (FaultSnapshot faultSnapshot : list) {
                Long id = faultSnapshot.getId();
                faultSnapshotService.syncData(id);
            }
        }
    }
}
