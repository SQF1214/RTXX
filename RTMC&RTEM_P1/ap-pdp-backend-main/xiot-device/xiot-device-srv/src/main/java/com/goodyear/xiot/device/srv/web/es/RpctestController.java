package com.goodyear.xiot.device.srv.web.es;



import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.dto.es.*;

import com.goodyear.xiot.device.api.model.vo.SyncSnapshotVo;
import com.goodyear.xiot.device.api.service.IDevRcpApi;
import com.goodyear.xiot.device.api.service.IDevRcpEsApi;

import feign.Feign;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

import java.util.List;

@RestController
@RequestMapping("/dev/rpcEs")
public class RpctestController {
    @Resource
    private IDevRcpEsApi devRcpEsApi;
    @Autowired // NOSONAR
    IDevRcpApi devRcpApi;
    @PostMapping("/select")
    public R<List<DeviceMetricData>> get(@RequestParam("index") String index,
                                         @RequestBody DeviceMetricsQuery query) {
//        DeviceMetricsQuery query = new DeviceMetricsQuery();
//        query.setStartTime(Date.from(Instant.parse("2025-07-20T00:00:00Z")));
//        query.setEndTime(Date.from(Instant.parse("2025-07-21T23:59:59Z")));
//        query.setArea("EXT");
//        query.setDeviceNo("P-E-3-PH-1");
//        query.setMinValue(5.0);
//        query.setPageNumber(1);
//        query.setPageSize(10);
        // 基本查询
        R<List<DeviceMetricData>> result = devRcpEsApi.queryDeviceMetrics(index, query);
        return new R<>(R.SUCCESS,"查询成功",result.getData());
    }
    @PostMapping("/syncSnapshot")
    public  R<String> syncSnapshot(@RequestBody SyncSnapshotVo syncSnapshotVo) {
        R<String> stringR = devRcpApi.syncSnapshot(syncSnapshotVo);
        return new R<>(R.SUCCESS,"查询成功",stringR.getData());
    }
    @PostMapping("/test/vib")
    public  R<List<VibrationData>> vib(@RequestBody VibrationMetricsQuery query) {

        R<List<VibrationData>> result = devRcpEsApi.queryVibrationMetrics("ext3_vibration", query);

        return new R<>(R.SUCCESS,"查询成功",result.getData());
    }
    @PostMapping("/sku")
    public R<List<SkuMetricData>> get(@RequestBody SkuMetricsQuery query) {
//        DeviceMetricsQuery query = new DeviceMetricsQuery();
//        query.setStartTime(Date.from(Instant.parse("2025-07-20T00:00:00Z")));
//        query.setEndTime(Date.from(Instant.parse("2025-07-21T23:59:59Z")));
//        query.setArea("EXT");
//        query.setDeviceNo("P-E-3-PH-1");
//        query.setMinValue(5.0);
//        query.setPageNumber(1);
//        query.setPageSize(10);
        // 基本查询
        R<List<SkuMetricData>> result = devRcpEsApi.querySkuMetrics("device_metrics_electricity_ms_sku", query);
        return new R<>(R.SUCCESS,"查询成功",result.getData());
    }
}
