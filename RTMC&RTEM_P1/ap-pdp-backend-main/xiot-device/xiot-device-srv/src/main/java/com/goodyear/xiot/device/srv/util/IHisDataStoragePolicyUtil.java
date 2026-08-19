package com.goodyear.xiot.device.srv.util;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.store.service.AbstractStoragePolicy;
import com.goodyear.xiot.device.srv.store.service.IMetaDataService;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevEventDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropertyDto;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.store.service.AbstractStoragePolicy;
import com.goodyear.xiot.device.srv.store.service.IMetaDataService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import reactor.util.function.Tuple2;
import reactor.util.function.Tuple3;
import reactor.util.function.Tuples;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/12/1 14:08
 **/
@Component
@Slf4j
public class IHisDataStoragePolicyUtil {
    private static final int CLEAN_VALVE = 30;
    //默认数据存储策略,每个属性为一行数据
    private final Map<String, AbstractStoragePolicy> policies = new ConcurrentHashMap<>();
    private final AbstractStoragePolicy defaultPolicy;
    /**
     * 内部维护一个物模型数据缓存map
     */
    private final Map<String, ModelThread> modelMap = new HashMap<>();
    @Resource
    @Lazy
    protected ProdUtils prodUtils;
    @Resource
    @Lazy
    private IMetaDataService metaDataService;


    public IHisDataStoragePolicyUtil(ObjectProvider<AbstractStoragePolicy> policies) {
        for (AbstractStoragePolicy policy : policies) {
            this.policies.put(policy.getId(), policy);
        }
        this.defaultPolicy = this.policies.get(DeviceConstant.DEFAULT_STORE_POLICY);
    }

    public AbstractStoragePolicy getStoragePolicy(String id) {
        return id == null ? this.defaultPolicy : this.policies.get(id);
    }

    public AbstractStoragePolicy getStoragePolicy(String tenantId, String prodNo) {
        return this.policies.get(prodUtils.getStoragePolicy(tenantId, prodNo));
    }

    /**
     * 从缓存中获取数据
     *
     * @param tenantId
     * @param prodNo
     * @return 缓存的key
     */
    protected ModelThread getValue(String tenantId, String prodNo) {
        String key = getKey(tenantId, prodNo);
        if (modelMap.containsKey(key)) {
            //存在则计数器+1
            modelMap.get(key).count.getAndIncrement();
            return modelMap.get(key);
        }
        synchronized (modelMap) {
            if (modelMap.containsKey(key)) {
                //双重锁判断
                modelMap.get(key).count.getAndIncrement();
                return modelMap.get(key);
            } else {
                return updateModelMap(tenantId, prodNo);
            }
        }
    }

    /**
     * 更新物模型内存缓存
     * 1.更新关系数据库物模型的时候需要同步更新内存物模型
     * 2.内存缓存map找不到所需物模型的时候需要再去redis查询一遍然后修改缓存的物模型
     *
     * @param tenantId
     * @param prodNo
     * @return
     */
    public ModelThread updateModelMap(String tenantId, String prodNo) {
        JSONObject metaData = metaDataService.getMetaData(tenantId, prodNo);
        String key = getKey(tenantId, prodNo);
        if (metaData != null) {
            //redis中不为空，加入到内存缓存中
            ModelThread modelThread = new ModelThread(metaData);
            modelMap.put(key, modelThread);
            return modelThread;
        }
        //redis中为空，不添加
        modelMap.put(key, null);
        return null;
    }

    /**
     * 缓存key的存储规则
     *
     * @param tenantId
     * @param prodNo
     * @return
     */
    protected String getKey(String tenantId, String prodNo) {
        return XiotDevConstant.getRedisProdModel(tenantId, prodNo);
    }

    /**
     * 缓存数据过大时，进行不常用的物模型清理
     */
    protected void clearCache() {
        //暂时设置，当size达到30就开始清理内存空间
        if (modelMap.size() >= CLEAN_VALVE) {
            synchronized (modelMap) {
                if (modelMap.size() >= CLEAN_VALVE) {
                    //获取所有的使用次数的平均值
                    int avg = modelMap.keySet().stream().mapToInt(e -> modelMap.get(e).count.get()).sum() / modelMap.size();
                    //小于平均值的清空
                    modelMap.entrySet().removeIf(item -> item.getValue().count.get() < avg);
                    //大于平均值的，进行基数降低
                    modelMap.forEach((k, v) -> v.count.set(v.count.get() - avg));
                }
            }
        }
    }

    public void updateHisPropertyData(List<XiotDevPropertyDto> dataList) {
        Map<Tuple2<String, String>, List<XiotDevPropertyDto>> groupMap = dataList.stream()
                //这里的分组是为了重用物模型
                .collect(Collectors.toMap(e -> Tuples.of(e.getTenantId(), e.getProductNo()), e -> {
                    List<XiotDevPropertyDto> list = new ArrayList<>();
                    list.add(e);
                    return list;
                }, (e1, e2) -> {
                    e1.addAll(e2);
                    return e1;
                }));
        groupMap.forEach((k, v) -> {
            //获取物模型
            ModelThread modelThread = getValue(k.getT1(), k.getT2());
            if (modelThread == null) {
                String prodModelKey = getKey(k.getT1(), k.getT2());
                log.warn("【设备属性上报】：redis中不存在指定的{}的物模型数据，属性上报失败", prodModelKey);
            } else {
                //属性数据list转map,加快查找
                Map<String, JSONObject> propMap = prodUtils.getModelPropMetricCache(modelThread.getProperties().stream());
                //设置物模型
                v.forEach(e -> e.setMetaData(propMap));
                //获取存储策略
                AbstractStoragePolicy dataService = getStoragePolicy(modelThread.getStoragePolicy());
                //存储数据
                dataService.updateHisPropertyData(v);
            }
        });
        clearCache();
    }

    public void updateHisEventData(List<XiotDevEventDto> dataList) {
        Map<Tuple3<String, String, String>, List<XiotDevEventDto>> groupMap = dataList.stream()
                //这里的分组是为了重用物模型
                .collect(Collectors.toMap(e -> Tuples.of(e.getTenantId(), e.getProductNo(), e.getEventType()), e -> {
                    List<XiotDevEventDto> list = new ArrayList<>();
                    list.add(e);
                    return list;
                }, (e1, e2) -> {
                    e1.addAll(e2);
                    return e1;
                }));
        for (Map.Entry<Tuple3<String, String, String>, List<XiotDevEventDto>> entry : groupMap.entrySet()) {
            Tuple3<String, String, String> k = entry.getKey();
            List<XiotDevEventDto> v = entry.getValue();
            //获取物模型
            ModelThread modelThread = getValue(k.getT1(), k.getT2());
            String prodModelKey = getKey(k.getT1(), k.getT2());
            String eventType = k.getT3();
            if (modelThread == null) {
                log.warn("【设备事件上报】：redis中不存在指定的{}的物模型数据，事件上报失败", prodModelKey);
            } else {
                boolean haveEvent = false;
                for (JSONObject event : modelThread.getEvents()) {
                    if (event.getString(MetaDataConstant.MODEL_METRIC).equals(eventType)) {
                        haveEvent = true;
                        //事件中outputData的定义跟服务中inputData定义是一致的，可以调用服务输入参数的的list转map方法进行加快查找
                        List<JSONObject> outputData = event.getJSONArray(MetaDataConstant.MODEL_OUTPUT_DATA).toJavaList(JSONObject.class);
                        Map<String, JSONObject> outputDataMap = prodUtils.getModelServiceMetricCache(outputData.stream());
                        event.put(MetaDataConstant.MODEL_OUTPUT_DATA, outputDataMap);
                        //设置物模型
                        v.forEach(e -> e.setEventMetaData(event));
                        //获取存储策略
                        AbstractStoragePolicy dataService = getStoragePolicy(modelThread.getStoragePolicy());
                        //存储数据
                        dataService.updateHisEventData(v);
                    }
                }
                if (!haveEvent) {
                    log.warn("【设备事件上报】：未识别到指定{}物模型数据中的{}事件，事件上报失败 ", prodModelKey, k.getT3());
                }
            }
        }
        clearCache();
    }


    /**
     * 内部维护一个缓存物模型数据的类
     */
    public static class ModelThread {
        private final String metaStr;
        AtomicInteger count = new AtomicInteger(0);

        public ModelThread(JSONObject metaModel) {
            metaStr = metaModel.toJSONString();
        }

        /**
         * 获取物模型中的属性  注意直接获取会修改modelMap中的属性值里面的嵌套字段的值，导致下次处理出现格式问题，这里直接深拷贝避免问题
         *
         * @return
         */
        public List<JSONObject> getProperties() {
            return JSON.parseObject(metaStr).getJSONArray(MetaDataConstant.METADATA_TYPE_PROPERTY).toJavaList(JSONObject.class);

        }

        public List<JSONObject> getEvents() {
            return JSON.parseObject(metaStr).getJSONArray(MetaDataConstant.METADATA_TYPE_EVENT).toJavaList(JSONObject.class);
        }

        public String getStoragePolicy() {
            return JSON.parseObject(metaStr).getJSONObject(MetaDataConstant.METADATA_TYPE_PROFILES).getString(MetaDataConstant.MODEL_STORE_POLICY);
        }

    }


}
