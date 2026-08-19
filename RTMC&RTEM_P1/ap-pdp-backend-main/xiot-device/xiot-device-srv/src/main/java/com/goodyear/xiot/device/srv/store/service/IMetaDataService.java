package com.goodyear.xiot.device.srv.store.service;

import com.alibaba.fastjson.JSONObject;

/**
 * 〈功能概述〉<br>
 * 物模型元数据接口
 *
 * @interfacename: IMetaDataService
 * @package: com.goodyear.xiot.device.srv.store.service
 * @author: fred
 * @date: 2022/1/3 8:57
 */
public interface IMetaDataService {
    /**
     * 获取物模型
     *
     * @param tenantId
     * @param productNo
     */
    JSONObject getMetaData(String tenantId, String productNo);


    /**
     * 修改产品物模型统一调用这个方法
     * 可以在这里添加监听事件
     *
     * @param tenantId
     * @param productNo
     * @param metaData
     */
    void updateMetaData(String tenantId, String productNo, String metaData);

    /**
     * 普通设备影子数据上报
     * @param shadowData
     * @param key
     * @param value
     * @param timestamp
     */
    void shadowReport(JSONObject shadowData, String key, Object value, Long timestamp);

    /**
     * 结构体设备影子数据上报
     * @param shadowData
     * @param key
     * @param value
     * @param timestamp
     * @param parentKey
     */
    void shadowChildReport(JSONObject shadowData, String key, Object value, Long timestamp, String parentKey);


}
