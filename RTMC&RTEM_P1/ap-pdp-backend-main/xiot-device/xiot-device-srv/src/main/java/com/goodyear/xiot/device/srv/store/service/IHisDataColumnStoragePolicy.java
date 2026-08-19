package com.goodyear.xiot.device.srv.store.service;

import com.alibaba.fastjson.JSONObject;
import com.goodyear.xiot.device.srv.entity.XiotPictureAtta;
import com.google.gson.internal.LinkedTreeMap;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropertyDto;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.dto.TimeSeriesData;
import com.goodyear.xiot.device.srv.entity.XiotPictureAtta;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.util.function.Tuple2;
import reactor.util.function.Tuples;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/12/1 15:37
 **/
@Slf4j
@Component
public class IHisDataColumnStoragePolicy extends AbstractStoragePolicy {

    @Override
    public String getId() {
        return DeviceConstant.COLUMN_STORE_POLICY;
    }

    @Override
    public String getName() {
        return "默认-列式存储";
    }

    @Override
    public String getDescription() {
        return "每个设备的全部属性为一行数据.需要设备每次上报全部属性.";
    }

    @Override
    public Tuple2<String, List<TimeSeriesData>> convertPropertyMessage(XiotDevPropertyDto propertyDto) {
        Map<String, Object> properties = propertyDto.getProperties();
        Map<String, JSONObject> metaData = propertyDto.getMetaData();
        Iterator<Map.Entry<String, Object>> iterator = properties.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Object> entry = iterator.next();
            if (!metaData.containsKey(entry.getKey())) {
                log.warn("【设备属性上报】：未识别到指定{}物模型数据中的{}属性，属性被忽略 ", XiotDevConstant.getRedisProdModel(propertyDto.getTenantId(), propertyDto.getProductNo()), entry.getKey());
                iterator.remove();
            } else {
                String type = metaData.get(entry.getKey()).getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE);
                //图片类型的数据base64不存到es中，暂时存在mysql中，es中存储图片索引或地址，之后迁移到对象服务器
                if (type.equals(MetaDataConstant.METADATA_DATATYPE_IMAGE)) {
                    XiotPictureAtta xiotPictureAtta = new XiotPictureAtta();
                    xiotPictureAtta.setPicData(entry.getValue().toString());
                    xiotPictureAtta.insert();
                    properties.put(entry.getKey(), xiotPictureAtta.getId());
                } else if (MetaDataConstant.METADATA_DATATYPE_STRUCT.equals(type)) {
                    JSONObject structDto = metaData.get(entry.getKey()).getJSONObject(MetaDataConstant.MODEL_STRUCT);
                    LinkedTreeMap<String, Object> childValueMap = (LinkedTreeMap) entry.getValue();
                    Iterator<Map.Entry<String, Object>> childIte = childValueMap.entrySet().iterator();
                    while (childIte.hasNext()) {
                        Map.Entry<String, Object> childEntry = childIte.next();
                        if (!structDto.containsKey(childEntry.getKey())) {
                            log.warn("【设备属性上报】：未识别到指定{}物模型数据中结构体{}定义的{}属性，属性被忽略 ", XiotDevConstant.getRedisProdModel(propertyDto.getTenantId(), propertyDto.getProductNo()), entry.getKey(), childEntry.getKey());
                            childIte.remove();
                        } else {
                            String childType = structDto.getJSONObject(childEntry.getKey()).getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE);
                            //图片类型的数据base64不存到es中，暂时存在mysql中，es中存储图片索引或地址，之后迁移到对象服务器
                            if (childType.equals(MetaDataConstant.METADATA_DATATYPE_IMAGE)) {
                                XiotPictureAtta xiotPictureAtta = new XiotPictureAtta();
                                xiotPictureAtta.setPicData(childEntry.getValue().toString());
                                xiotPictureAtta.insert();
                                childValueMap.put(childEntry.getKey(), xiotPictureAtta.getId());
                            }
                        }
                    }
                }
            }
        }
        properties.put("deviceNo", propertyDto.getDeviceNo());
        List<TimeSeriesData> list = new ArrayList<>();
        list.add(TimeSeriesData.of(propertyDto.getTimestamp(), properties));
        return Tuples.of(this.hisDataStorageEngine.getPropMetric(propertyDto.getTenantId(), propertyDto.getProductNo()), list, propertyDto.getMetaData());
    }

}
