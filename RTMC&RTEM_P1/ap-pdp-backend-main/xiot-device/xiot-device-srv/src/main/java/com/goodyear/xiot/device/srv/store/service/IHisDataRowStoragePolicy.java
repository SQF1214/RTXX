package com.goodyear.xiot.device.srv.store.service;

import com.alibaba.fastjson.JSONObject;
import com.google.gson.internal.LinkedTreeMap;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropertyDto;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.dto.TimeSeriesData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.util.function.Tuple2;
import reactor.util.function.Tuples;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/11/30 16:38
 **/
@Slf4j
@Component
public class IHisDataRowStoragePolicy extends AbstractStoragePolicy {


    @Override
    public String getId() {
        return DeviceConstant.ROW_STORE_POLICY;
    }

    @Override
    public String getName() {
        return "默认-行式存储";
    }

    @Override
    public String getDescription() {
        return "每个设备的每一个属性为一行数据.适合设备每次上报部分属性.";
    }

    @Override
    public Tuple2<String, List<TimeSeriesData>> convertPropertyMessage(XiotDevPropertyDto propertyDto) {
        //属性数据list转map,加快查找
        List<TimeSeriesData> timeSeriesData = new ArrayList<>();
        for (Map.Entry<String, Object> entry : propertyDto.getProperties().entrySet()) {
            JSONObject currentMetric = propertyDto.getMetaData().get(entry.getKey());
            if (currentMetric == null) {
                log.warn("【设备属性上报】：未识别到指定{}物模型数据中的{}属性，属性被忽略 ", XiotDevConstant.getRedisProdModel(propertyDto.getTenantId(), propertyDto.getProductNo()), entry.getKey());
            } else {
                Map<String, Object> data = new HashMap<>();
                data.put("deviceNo", propertyDto.getDeviceNo());
                data.put("metric", entry.getKey());
                String type = currentMetric.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE);
                if (setValue(type, data, entry.getValue(), () -> {
                    LinkedTreeMap<String, Object> structObject = (LinkedTreeMap<String, Object>) entry.getValue();
                    for (Map.Entry<String, Object> structEntry : structObject.entrySet()) {
                        Map<String, Object> childData = new HashMap<>();
                        childData.put("deviceNo", propertyDto.getDeviceNo());
                        childData.put("metric", entry.getKey() + "." + structEntry.getKey());
                        String structType = currentMetric.getJSONObject(MetaDataConstant.MODEL_STRUCT).getJSONObject(structEntry.getKey()).getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE);
                        if (setValue(structType, childData, structEntry.getValue(), () -> {
                        })) {
                            timeSeriesData.add(TimeSeriesData.of(propertyDto.getTimestamp(), childData));
                        }
                    }
                })) {
                    //结构体数据的添加在里面，不写在外面
                    if (!MetaDataConstant.METADATA_DATATYPE_STRUCT.equals(type)) {
                        timeSeriesData.add(TimeSeriesData.of(propertyDto.getTimestamp(), data));

                    }
                }
            }

        }
        return Tuples.of(hisDataStorageEngine.getPropMetric(propertyDto.getTenantId(), propertyDto.getProductNo()), timeSeriesData);
    }


    private boolean setValue(String type, Map<String, Object> data, Object value, Runnable runnable) {
        String originalValue = value.toString();
        try {
            switch (type) {
                case MetaDataConstant.METADATA_DATATYPE_BOOL:
                case MetaDataConstant.METADATA_DATATYPE_INT:
                    data.put("value", originalValue);
                    data.put("numValue", Integer.parseInt(originalValue));
                    break;
                case MetaDataConstant.METADATA_DATATYPE_FLOAT:
                    data.put("value", originalValue);
                    data.put("numValue", Double.parseDouble(originalValue));
                    break;
                case MetaDataConstant.METADATA_DATATYPE_TEXT:
                case MetaDataConstant.METADATA_DATATYPE_TIME:
                case MetaDataConstant.METADATA_DATATYPE_ENUM:
                    data.put("value", originalValue);
                    break;
                case MetaDataConstant.METADATA_DATATYPE_STRUCT:
                    runnable.run();
                    break;
                default:
                    log.warn("【物模型解析异常】：未识别的类型{}", type);
                    break;
            }
        } catch (NumberFormatException e) {
            log.error("数据转换错误：源数据={}，type={}", originalValue, type);
            return false;
        }
        return true;

    }

}
