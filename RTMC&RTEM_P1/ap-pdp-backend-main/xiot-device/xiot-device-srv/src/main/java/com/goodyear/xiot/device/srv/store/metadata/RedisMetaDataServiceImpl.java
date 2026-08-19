package com.goodyear.xiot.device.srv.store.metadata;

import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.goodyear.xiot.device.srv.entity.XiotDevProdModel;
import com.goodyear.xiot.device.srv.service.XiotDevProdModelService;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.entity.XiotDevProdModel;
import com.goodyear.xiot.device.srv.service.XiotDevProdModelService;
import com.goodyear.xiot.device.srv.store.service.IMetaDataService;
import com.goodyear.xiot.device.srv.util.IHisDataStoragePolicyUtil;
import com.goodyear.xiot.device.srv.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

import javax.annotation.Resource;

/**
 * 〈功能概述〉<br>
 *
 * @className: RedisMetaDataService
 * @package: com.goodyear.xiot.device.srv.store.metadata
 * @author: fred
 * @date: 2022/1/3 8:59
 */
@Lazy
@Service
@Slf4j
public class RedisMetaDataServiceImpl implements IMetaDataService {

    @Resource
    RedisUtil redisUtil;
    @Resource
    @Lazy
    private IHisDataStoragePolicyUtil policyUtil;
    @Resource
    private XiotDevProdModelService prodModelService;

    @Override
    public JSONObject getMetaData(String tenantId, String productNo) {
        Object metaData = redisUtil.get(XiotDevConstant.getRedisProdModel(tenantId, productNo));
        if (metaData == null) {
            XiotDevProdModel prodModel = prodModelService.getLatestProdModel(tenantId, productNo);
            Assert.notNull(prodModel, () -> CharSequenceUtil.format("查找物模型异常：租户id={},产品prodNo={}的物模型为空", tenantId, productNo));
            return JSON.parseObject(prodModel.getProdModel());
        }
        return (JSONObject) metaData;
    }


    @Override
    public void updateMetaData(String tenantId, String productNo, String metaData) {
        JSONObject modelData = JSON.parseObject(metaData);
        String key = XiotDevConstant.getRedisProdModel(tenantId, productNo);
        log.info("更新产品物模型...");
        redisUtil.set(key, modelData);
        log.info("更新内存物模型缓存...");
        policyUtil.updateModelMap(tenantId, productNo);
    }

    @Override
    public void shadowReport(JSONObject shadowData, String key, Object value, Long timestamp) {
        shadowData.getJSONObject("state").getJSONObject("reported").put(key, value);
        JSONObject timestampValue = new JSONObject();
        timestampValue.put("timestamp", timestamp);
        shadowData.getJSONObject("metadata").getJSONObject("reported").put(key, timestampValue);
        shadowData.put("timestamp", timestamp);
    }

    @Override
    public void shadowChildReport(JSONObject shadowData, String key, Object value, Long timestamp, String parentKey) {
        JSONObject reportValue = shadowData.getJSONObject("state").getJSONObject("reported");
        JSONObject parenState = reportValue.getJSONObject(parentKey);
        if (parenState == null) {
            parenState = new JSONObject();
            reportValue.put(parentKey, parenState);
        }
        parenState.put(key, value);
        JSONObject timestampValue = new JSONObject();
        timestampValue.put("timestamp", timestamp);
        JSONObject metadataValue = shadowData.getJSONObject("metadata").getJSONObject("reported");
        JSONObject parentMeta = metadataValue.getJSONObject(parentKey);
        if (parentMeta == null) {
            parentMeta = new JSONObject();
            metadataValue.put(parentKey, parentMeta);
        }
        parentMeta.put(key, timestampValue);
        shadowData.put("timestamp", timestamp);

    }
}
