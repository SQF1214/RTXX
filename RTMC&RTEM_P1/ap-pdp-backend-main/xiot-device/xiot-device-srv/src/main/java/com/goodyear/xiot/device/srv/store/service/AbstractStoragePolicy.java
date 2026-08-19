package com.goodyear.xiot.device.srv.store.service;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.api.model.dto.DeviceEventDto;
import com.goodyear.xiot.device.api.model.dto.XiotAdminDeviceModelDataDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevEventDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropertyDto;
import com.goodyear.xiot.device.api.model.vo.DeviceEventVo;
import com.goodyear.xiot.device.api.model.vo.MapDevModelDataRespVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdModuleDataVo;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.dto.TimeSeriesData;
import com.goodyear.xiot.device.srv.web.share.vo.DeviceHistoryShareResVo;
import lombok.extern.slf4j.Slf4j;
import reactor.util.function.Tuple2;
import reactor.util.function.Tuples;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/11/30 17:03
 **/
@Slf4j
public abstract class AbstractStoragePolicy {

    @Resource
    protected HisDataStorageEngine hisDataStorageEngine;

    /**
     * @return 策略唯一标识
     */
    public abstract String getId();

    /**
     * @return 策略名称
     */
    public abstract String getName();

    /**
     * @return 说明
     */
    public abstract String getDescription();

    /**
     * 上报属性数据
     *
     * @param dataList
     */
    public void updateHisPropertyData(List<XiotDevPropertyDto> dataList) {
        dataList.stream().map(this::convertPropertyMessage).collect(Collectors.toMap(Tuple2::getT1, Tuple2::getT2, (e1, e2) -> {
            e1.addAll(e2);
            return e1;
        })).forEach((k, v) -> this.hisDataStorageEngine.saveBatch(k, v));
    }

    /**
     * 上报事件数据
     *
     * @param dataList
     */
    public void updateHisEventData(List<XiotDevEventDto> dataList) {
        dataList.stream().map(this::convertEventMessage).collect(Collectors.toMap(Tuple2::getT1, Tuple2::getT2, (e1, e2) -> {
            e1.addAll(e2);
            return e1;
        })).forEach((k, v) -> this.hisDataStorageEngine.saveBatch(k, v));
    }

    /**
     * 属性数据格式转换：不同的存储策略格式不同
     *
     * @param propertyDto
     * @return
     */
    public abstract Tuple2<String, List<TimeSeriesData>> convertPropertyMessage(XiotDevPropertyDto propertyDto);

    /**
     * 事件数据格式转换：不同存储策略事件存储格式一样
     *
     * @param eventDto
     * @return
     */
    public Tuple2<String, List<TimeSeriesData>> convertEventMessage(XiotDevEventDto eventDto) {
        List<TimeSeriesData> list = new ArrayList<>();
        String esIndex = this.hisDataStorageEngine.getEventMetric(eventDto.getTenantId(), eventDto.getProductNo(), eventDto.getEventType());
        Map<String, Object> properties = eventDto.getContent();
        if (eventDto.getEventMetaData().getJSONObject(MetaDataConstant.MODEL_OUTPUT_DATA) == null) {
            log.error("【设备事件上报】：【物模型解析异常】未识别到指定{}物模型数据中的{}事件的输出属性字段", XiotDevConstant.getRedisProdModel(eventDto.getTenantId(), eventDto.getProductNo()), eventDto.getEventType());
        } else {
            JSONObject metaData = eventDto.getEventMetaData().getJSONObject(MetaDataConstant.MODEL_OUTPUT_DATA);
            Iterator<Map.Entry<String, Object>> iterator = properties.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, Object> entry = iterator.next();
                if (!metaData.containsKey(entry.getKey())) {
                    log.warn("【设备事件上报】：未识别到指定{}物模型数据中的{}事件中的{}输出属性，属性被忽略 ", XiotDevConstant.getRedisProdModel(eventDto.getTenantId(), eventDto.getProductNo()), eventDto.getEventType(), entry.getKey());
                    iterator.remove();
                }
            }
            String type = eventDto.getEventMetaData().getString(MetaDataConstant.MODEL_TYPE);
            String name = eventDto.getEventMetaData().getString(MetaDataConstant.MODEL_NAME);
            properties.put("deviceNo", eventDto.getDeviceNo());
            properties.put("eventType", type);
            properties.put("eventName", name);
            list.add(TimeSeriesData.of(eventDto.getTimestamp(), properties));
            return Tuples.of(esIndex, list);
        }
        return Tuples.of(esIndex, list);
    }

    /**
     * 分页获取事件数据
     *
     * @param page
     * @param eventDto
     * @return
     */
    public Page<DeviceEventVo> getDeviceEventVoPage(Page<DeviceEventVo> page, DeviceEventDto eventDto) {
        return this.hisDataStorageEngine.getDeviceEventVoPage(page, eventDto);
    }

    /**
     * 首页地图：点击弹窗获取属性数据
     *
     * @param tenantId
     * @param prodNo
     * @param devNo
     * @param signList
     * @return
     */
    public List<MapDevModelDataRespVo> getDevDataForMap(String tenantId, String prodNo, String devNo, List<String> signList) {
        if (signList.isEmpty()) {
            return Collections.emptyList();
        }
        return this.hisDataStorageEngine.getDevDataForMap(tenantId, prodNo, devNo, signList);
    }

    /**
     * rpc接口使用  查询属性上报数据
     *
     * @param dto 查询dto
     */
    public XiotDevProdModuleDataVo getModelDetail(XiotAdminDeviceModelDataDto dto) throws IOException {
        return this.hisDataStorageEngine.getModelDetail(dto);
    }

   public Map<String, List<JSONObject>> getHistoryDataForOneProd(DeviceHistoryShareResVo resVo, boolean chartReturn) {
        return this.hisDataStorageEngine.getHistoryDataForOneProd(resVo,chartReturn);
    }
}
