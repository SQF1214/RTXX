package com.goodyear.xiot.device.api.service;

import com.goodyear.xiot.device.api.model.dto.es.*;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.FeignInterceptor;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricData;
import com.goodyear.xiot.device.api.service.hytrix.DeviceRpcApiHystrix;
import org.springframework.cloud.openfeign.FeignClient;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(
        value = "xiot-device-srv",
        fallback = DeviceRpcApiHystrix.class,
        configuration = FeignInterceptor.class,
        contextId = "es"
)
public interface IDevRcpEsApi {
    @ApiOperation("根据条件查询设备指标数据")
    @PostMapping("/rpc/device/es/query")
    R<List<DeviceMetricData>> queryDeviceMetrics(
            @RequestParam("index") String index,
            @RequestBody DeviceMetricsQuery query);


    @ApiOperation("根据条件查询SKU指标数据")
    @PostMapping("/rpc/device/es/querySkuMetrics")
    R<List<SkuMetricData>> querySkuMetrics(
            @RequestParam("index") String index,
            @RequestBody SkuMetricsQuery query);

    /**
     * 根据SKU获取平均能耗数据
     * @param sku SKU编号
     * @return 平均能耗数据
     */
    @GetMapping(value = "/rpc/device/sku/avg-energy")
    R<SkuAvgEnergyTableVo> getSkuAvgEnergyBySku(@RequestParam("sku") String sku);

    /**
     * 查询振动数据
     * @param index ES索引名称 (例如: "ext3_vibration")
     * @param query 查询参数
     * @return R<List<VibrationData>>
     */
    @PostMapping(value = "/rpc/device/vibration")
    R<List<VibrationData>> queryVibrationMetrics(@RequestParam("index") String index, @RequestBody VibrationMetricsQuery query);
}
