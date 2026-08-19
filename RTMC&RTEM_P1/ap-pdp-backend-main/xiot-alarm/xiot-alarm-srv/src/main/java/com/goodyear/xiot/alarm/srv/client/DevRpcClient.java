package com.goodyear.xiot.alarm.srv.client;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.dto.AlarmInfo;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.dto.EquipmentConfigurationDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdDto;
import com.goodyear.xiot.device.api.model.dto.es.*;
import com.goodyear.xiot.device.api.model.vo.SyncSnapshotVo;
import com.goodyear.xiot.device.api.service.IDevRcpApi;
import com.goodyear.xiot.device.api.service.IDevRcpEsApi;
import com.goodyear.xiot.system.api.mail.rpc.INoticeConfigGTYRpcApi;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDictVo;
import com.goodyear.xiot.system.api.service.ISystemRpcApi;

import java.time.LocalDateTime;
import java.util.Map;

import com.google.gson.JsonObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import javax.annotation.Resource;
import java.util.List;
import java.util.Optional;

@Component
@Slf4j
public class DevRpcClient {

    @Autowired // NOSONAR
    IDevRcpApi devRcpApi;
    @Autowired // NOSONAR
    IDevRcpEsApi iDevRcpEsApi;

    public XiotDevProdDto getProdByProdNo(String prodNo){
        R<XiotDevProdDto> r = devRcpApi.getProdByNo(prodNo);
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }


    public XiotDevDeviceDto getDevById(Long devId){
        R<XiotDevDeviceDto> r = devRcpApi.getDevById(devId);
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }


    public XiotDevDeviceDto getDevByDevNo(String devNo){
        R<XiotDevDeviceDto> r = devRcpApi.getDev(devNo);
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }

    /**
     *
     * @param index RTMC:device_metrics,RTEM_15分钟级:device_metrics_electricity
     * @param query
     * @return
     */
    public List<DeviceMetricData> queryDeviceMetrics(String index, DeviceMetricsQuery query){
        R<List<DeviceMetricData>> r = iDevRcpEsApi.queryDeviceMetrics(index, query);
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }


    /**
     * 通过RPC调用，根据SKU获取平均能耗
     * @param sku SKU编号
     * @return 包含平均能耗数据的Optional
     */
    public SkuAvgEnergyTableVo getSkuAvgEnergyBySku(String sku) {
//        R<SkuAvgEnergyTableVo> response = devRcpApi.getSkuAvgEnergyBySku(sku);
        R<SkuAvgEnergyTableVo> response = iDevRcpEsApi.getSkuAvgEnergyBySku(sku);
        if ("0000".equals(response.getCode()) && response.getData() != null) {
            return response.getData();
        } else {
            return null;
        }
    }

    public Long getExtruderDownTimes(LocalDateTime startTime, LocalDateTime endTime){
        R<Long> r = devRcpApi.getExtruderDownTimes(startTime,endTime);
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }

    public String syncSnapshot(SyncSnapshotVo syncSnapshotVo){
        R<String> r = devRcpApi.syncSnapshot(syncSnapshotVo);
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }

    public EquipmentConfigurationDto getEquipmentBySubPartId(String subPartId){
        R<EquipmentConfigurationDto> r = devRcpApi.getEquipmentBySubPartId(subPartId);
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }

    public List<VibrationData> queryVibrationMetrics(String index, VibrationMetricsQuery query){
        R<List<VibrationData>> r = iDevRcpEsApi.queryVibrationMetrics(index, query);
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }
}