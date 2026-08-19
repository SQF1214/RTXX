package com.goodyear.xiot.device.srv.util;

import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.service.PsMonitorPosService;
import com.goodyear.xiot.device.srv.service.XiotDevProdService;
import com.goodyear.xiot.device.srv.store.service.IMetaDataService;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.service.PsMonitorPosService;
import com.goodyear.xiot.device.srv.service.XiotDevProdService;
import com.goodyear.xiot.device.srv.store.service.IMetaDataService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/2/14 11:10
 **/
@Component
@Slf4j
public class ProdUtils {
    @Resource
    @Lazy
    private XiotDevProdService prodService;
    @Resource
    @Lazy
    private PsMonitorPosService posService;
    @Resource
    @Lazy
    private IMetaDataService metaDataService;

    /**
     * 检测物模型，属性/事件 sign重复的问题
     *
     * @param prodId
     * @param modelData
     * @return 错误信息
     */
    public static String checkModel(Long prodId, String modelData) {
        StringBuilder sb = new StringBuilder();
        JSONObject model = JSON.parseObject(modelData);
        //检查 property中是否有重复sign
        checkModel(model.getJSONArray(MetaDataConstant.METADATA_TYPE_PROPERTY), sb, prodId, "properties");
        JSONArray events = model.getJSONArray(MetaDataConstant.METADATA_TYPE_EVENT);
        Set<String> eventSet = new HashSet<>();
        //检查 Event 中是否有重复sign
        events.forEach(e -> {
            JSONObject event = (JSONObject) e;
            //检查 events->outputData 中是否有重复sign
            checkModel(event.getJSONArray(MetaDataConstant.MODEL_OUTPUT_DATA), sb, prodId, "events->outputData");
            boolean flag = eventSet.add(event.getString(MetaDataConstant.MODEL_METRIC));
            if (!flag) {
                String errorMsg = CharSequenceUtil.format("events中存在重复的sign={},prodId={} ", event.getString(MetaDataConstant.MODEL_METRIC), prodId);
                sb.append(errorMsg).append("\n");
                log.warn(errorMsg);
            }
        });
        return sb.toString();
    }

    /**
     * 检测物模型指定的prop是否重复
     *
     * @param properties
     * @param sb
     * @param prodId
     * @param prop
     */
    private static void checkModel(JSONArray properties, StringBuilder sb, Long prodId, String prop) {
        Set<String> propSet = new HashSet<>();
        properties.forEach(e -> {
            JSONObject property = (JSONObject) e;
            boolean flag = propSet.add(property.getString(MetaDataConstant.MODEL_METRIC));
            //未成功添加说明已经存在重复的sign
            if (!flag) {
                String errorMsg = CharSequenceUtil.format("{}中存在重复的sign={},prodId={} ", prop, property.getString(MetaDataConstant.MODEL_METRIC), prodId);
                sb.append(errorMsg).append("\n");
                log.warn(errorMsg);
            } else if ("properties".equals(prop) && property.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE).equals(MetaDataConstant.METADATA_DATATYPE_STRUCT)) {
                //如果是结构体再次进行校验结构体里面的数据
                property.getJSONArray(MetaDataConstant.MODEL_STRUCT).forEach(e2 -> {
                    JSONObject property2 = (JSONObject) e2;
                    String childSign = property.getString(MetaDataConstant.MODEL_METRIC) + "." + property2.getString(MetaDataConstant.MODEL_METRIC);
                    boolean flag2 = propSet.add(childSign);
                    if (!flag2) {
                        String errorMsg = CharSequenceUtil.format("{}结构体中存在重复的sign={},prodId={} ", prop, childSign, prodId);
                        sb.append(errorMsg).append("\n");
                        log.warn(errorMsg);
                    }
                });
            }
        });
    }

    /**
     * 获取指定物模型的属性字段
     *
     * @param tenantId
     * @param prodNo
     * @return
     */
    public List<JSONObject> getModelProperties(String tenantId, String prodNo) {
        //获取物模型
        JSONObject modelData = metaDataService.getMetaData(tenantId, prodNo);
        Assert.notNull(modelData, () -> {
            log.error("获取物模型失败：缓存中未获取到key={}的物模型", XiotDevConstant.getRedisProdModel(tenantId, prodNo));
            return "系统错误";
        });
        return modelData.getJSONArray(MetaDataConstant.METADATA_TYPE_PROPERTY).toJavaList(JSONObject.class);

    }

    /**
     * 获取指定物模型的服务字段
     * 所有的物模型获取服务定义都是从这里取的，在这里做一个全局的服务返回 为中山的设备定义
     *
     * @param tenantId
     * @param prodNo
     * @return
     */
    public List<JSONObject> getModelService(String tenantId, String prodNo) {
        //获取物模型
        JSONObject modelData = metaDataService.getMetaData(tenantId, prodNo);
        Assert.notNull(modelData, () -> {
            log.error("获取物模型失败：缓存中未获取到key={}的物模型", XiotDevConstant.getRedisProdModel(tenantId, prodNo));
            return "系统错误";
        });
        List<JSONObject> services = modelData.getJSONArray(MetaDataConstant.METADATA_TYPE_SERVICE).toJavaList(JSONObject.class);
        addGlobalService(services);
        return services;
    }

    String sendCommandServ = "{\"outputData\":[{\"specs\":{\"length\":\"20\"},\"name\":\"ICCID\",\"sign\":\"ICCID\",\"index\":false,\"type\":\"text\"},{\"specs\":{\"length\":\"27\"},\"name\":\"设备编码\",\"sign\":\"MN\",\"index\":false,\"type\":\"text\"},{\"specs\":{\"unit\":\"/\",\"min\":1,\"max\":100,\"step\":1},\"name\":\"指令执行情况\",\"sign\":\"ExeRtn\",\"index\":false,\"type\":\"int\"},{\"specs\":{\"length\":\"10\"},\"name\":\"固件版本号\",\"sign\":\"VERSION\",\"index\":false,\"type\":\"text\"},{\"specs\":{\"unit\":\"s\",\"min\":0,\"max\":16800,\"step\":1},\"name\":\"采集周期\",\"sign\":\"RtdInterval\",\"index\":false,\"type\":\"int\"},{\"specs\":{\"unit\":\"s\",\"min\":0,\"max\":86400,\"step\":1},\"name\":\"上报周期\",\"sign\":\"RtdInterval\",\"index\":false,\"type\":\"int\"},{\"specs\":{\"length\":\"14\"},\"name\":\"设备本地时间\",\"sign\":\"SystemTime\",\"index\":false,\"type\":\"text\"},{\"specs\":{\"unit\":\"V\",\"min\":0,\"max\":220,\"step\":1},\"name\":\"设备电压\",\"sign\":\"DC\",\"index\":false,\"type\":\"int\"}],\"returnInChart\":false,\"inputData\":[{\"specs\":{\"length\":\"6\"},\"name\":\"密码\",\"sign\":\"PW\",\"index\":false,\"type\":\"text\"},{\"specs\":{\"length\":\"4\"},\"name\":\"CN\",\"sign\":\"CN\",\"index\":false,\"type\":\"text\"},{\"specs\":{\"length\":\"100\"},\"name\":\"指令\",\"sign\":\"INS\",\"index\":false,\"type\":\"text\"},{\"specs\":{\"length\":\"10\"},\"name\":\"任务类型\",\"sign\":\"taskType\",\"index\":false,\"type\":\"text\"}],\"isStandard\":0,\"name\":\"设备指令调用\",\"sign\":\"sendCommand\",\"srvType\":3,\"prodId\":\"3164\",\"showInChart\":false,\"accessMode\":\"rw\",\"showInMap\":false,\"callType\":\"async\"}";
    public static String SNED_COMMAND_SERV_SIGN = "sendCommand";

    public void addGlobalService(List<JSONObject> services) {
        if (services.size() == 0) {
            services.add(JSON.parseObject(sendCommandServ));
        } else {
            ListIterator<JSONObject> iterator = services.listIterator();
            boolean isConflict = false;
            while (iterator.hasNext()) {
                JSONObject service = iterator.next();
                if (service.getString(MetaDataConstant.MODEL_METRIC).equals(SNED_COMMAND_SERV_SIGN)) {
                    isConflict = true;
                    break;
                }
            }
            if (!isConflict) {
                services.add(JSON.parseObject(sendCommandServ));
            }
        }
    }

    /**
     * 获取指定物模型的存储策略字段
     *
     * @param tenantId
     * @param prodNo
     * @return
     */
    public String getStoragePolicy(String tenantId, String prodNo) {
        JSONObject modelData = metaDataService.getMetaData(tenantId, prodNo);
        String storePolicy = modelData.getJSONObject(MetaDataConstant.METADATA_TYPE_PROFILES).getString(MetaDataConstant.MODEL_STORE_POLICY);
        return storePolicy == null ? DeviceConstant.DEFAULT_STORE_POLICY : storePolicy;

    }

    /**
     * 属性  list转map加快查找
     *
     * @param modelPropStream
     * @return
     */
    public Map<String, JSONObject> getModelPropMetricCache(Stream<JSONObject> modelPropStream) {
        return modelPropStream.collect(Collectors.toMap(prop -> prop.getString(MetaDataConstant.MODEL_METRIC), prop -> {
            String type = prop.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE);
            if (MetaDataConstant.METADATA_DATATYPE_STRUCT.equals(type) && CollectionUtils.isNotEmpty(prop.getJSONArray(MetaDataConstant.MODEL_STRUCT))) {
                List<JSONObject> structList = prop.getJSONArray(MetaDataConstant.MODEL_STRUCT).toJavaList(JSONObject.class);
                Map<String, JSONObject> structMap = structList.stream().collect(Collectors.toMap(struct -> struct.getString(MetaDataConstant.MODEL_METRIC), struct -> struct));
                prop.put(MetaDataConstant.MODEL_STRUCT, structMap);
            }
            return prop;
        }));

    }

    /**
     * 事件 outputData list转map加快查找
     *
     * @param modelEventStream
     * @return
     */
    public Map<String, JSONObject> getModelEventMetricCache(Stream<JSONObject> modelEventStream) {
        return modelEventStream.collect(Collectors.toMap(event -> event.getString(MetaDataConstant.MODEL_METRIC), event -> {
            if (CollectionUtils.isNotEmpty(event.getJSONArray(MetaDataConstant.MODEL_OUTPUT_DATA))) {
                List<JSONObject> outputDatas = event.getJSONArray(MetaDataConstant.MODEL_OUTPUT_DATA).toJavaList(JSONObject.class);
                Map<String, JSONObject> outputDataMap = outputDatas.stream().collect(Collectors.toMap(output -> output.getString(MetaDataConstant.MODEL_METRIC), output -> {
                    String type = output.getString(MetaDataConstant.MODEL_TYPE);
                    if (MetaDataConstant.METADATA_DATATYPE_STRUCT.equals(type) && CollectionUtils.isNotEmpty(output.getJSONArray(MetaDataConstant.MODEL_STRUCT))) {
                        List<JSONObject> structDtos = output.getJSONArray(MetaDataConstant.MODEL_STRUCT).toJavaList(JSONObject.class);
                        Map<String, JSONObject> structMap = structDtos.stream().collect(Collectors.toMap(struct -> struct.getString(MetaDataConstant.MODEL_METRIC), struct -> struct));
                        output.put(MetaDataConstant.MODEL_STRUCT, structMap);
                    }
                    return output;
                }));
                event.put(MetaDataConstant.MODEL_OUTPUT_DATA, outputDataMap);
            }
            return event;
        }));
    }


    /**
     * 服务 inputData list转map加快查找
     *
     * @param modelServiceInputStream
     * @return
     */
    public Map<String, JSONObject> getModelServiceMetricCache(Stream<JSONObject> modelServiceInputStream) {
        return modelServiceInputStream.collect(Collectors.toMap(input -> input.getString(MetaDataConstant.MODEL_METRIC), input -> {
            String type = input.getString(MetaDataConstant.MODEL_TYPE);
            if (MetaDataConstant.METADATA_DATATYPE_STRUCT.equals(type) && CollectionUtils.isNotEmpty(input.getJSONArray(MetaDataConstant.MODEL_STRUCT))) {
                List<JSONObject> structDtos = input.getJSONArray(MetaDataConstant.MODEL_STRUCT).toJavaList(JSONObject.class);
                Map<String, JSONObject> structMap = structDtos.stream().collect(Collectors.toMap(struct -> struct.getString(MetaDataConstant.MODEL_METRIC), struct -> struct));
                input.put(MetaDataConstant.MODEL_STRUCT, structMap);
            }
            return input;
        }));
    }

    public static String copyProfiles(String source, String target) {
        JSONObject sourceMetaData = JSON.parseObject(source);
        JSONObject newPro = sourceMetaData.getJSONObject(MetaDataConstant.METADATA_TYPE_PROFILES);
        JSONObject copyMetaData = JSON.parseObject(target);
        copyMetaData.put(MetaDataConstant.METADATA_TYPE_PROFILES, newPro);
        return copyMetaData.toJSONString();
    }


    /**
     * 判断是否有指定的产品
     *
     * @param prodId 产品Id
     * @return
     */
    public void validateProduct(Long prodId) {
        LambdaQueryWrapper<XiotDevProd> countQuery = new LambdaQueryWrapper<>();
        countQuery.eq(XiotDevProd::getProdId, prodId);
        int num = prodService.count(countQuery);
        Assert.isTrue(num == 1, "产品不存在或产品ID错误");
    }
    /**
     * 判断是否有指定的点位
     *
     * @param posId 点位Id
     * @return
     */
    public String validatePos(String posId) {
        if (!posId.isEmpty()) {
            LambdaQueryWrapper<PsMonitorPos> countQuery = new LambdaQueryWrapper<>();
            countQuery.eq(PsMonitorPos::getPosId, posId);
            countQuery.eq(PsMonitorPos::getIsDelete, 0);
            int num = posService.count(countQuery);
            if (num >= 1) {
                return posId;
            }else {
                return "";
            }
        }  return posId;
    }
}
