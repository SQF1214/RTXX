package com.goodyear.xiot.device.srv.web.frontend.snapshot;


import com.goodyear.xiot.device.srv.entity.FaultSnapshot;
import com.goodyear.xiot.device.srv.entity.FaultSnapshotDetail;
import lombok.Data;
import java.util.List;

@Data
public class FaultSnapshotRequest {
    private FaultSnapshot snapshot;
    private List<FaultSnapshotDetail> details;
}
