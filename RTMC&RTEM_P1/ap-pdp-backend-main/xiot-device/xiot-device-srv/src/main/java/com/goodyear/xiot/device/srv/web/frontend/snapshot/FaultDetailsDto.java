package com.goodyear.xiot.device.srv.web.frontend.snapshot;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.goodyear.xiot.device.srv.entity.FaultSnapshotDetail;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class FaultDetailsDto {
    private FaultSnapshotDetail detail;

    private List<FaultDetailVo> data;

}
