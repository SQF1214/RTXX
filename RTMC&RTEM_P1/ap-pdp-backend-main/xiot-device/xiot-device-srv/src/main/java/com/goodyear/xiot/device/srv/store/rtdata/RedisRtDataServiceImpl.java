package com.goodyear.xiot.device.srv.store.rtdata;

import com.alibaba.fastjson.JSONObject;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.store.service.IRtDataService;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevCtrlDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropertyDto;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.store.metadata.RedisMetaDataServiceImpl;
import com.goodyear.xiot.device.srv.store.service.IRtDataService;
import com.goodyear.xiot.device.srv.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.*;

/**
 * 〈功能概述〉<br>
 *
 * @className: RedisRtDataService
 * @package: com.goodyear.xiot.device.srv.store.rtdata
 * @author: fred
 * @date: 2021/12/27 8:05
 */
@Service
@Slf4j
public class RedisRtDataServiceImpl implements IRtDataService {

    @Resource
    private RedisUtil redisUtil;
    @Resource
    private XiotDevDeviceService deviceService;
    @Resource
    private RedisMetaDataServiceImpl metaDataService;
    @Resource(name = "redisStringTemplate")
    private RedisTemplate<String, String> redisTemplate;

    @Override
    public void updateRtData(List<XiotDevPropertyDto> dataList) {
        //存储实时数据
        Map<String, String> rtdataMap = new HashMap<>(100);
        //存储最后一次上报时间
        Map<String, Long> lastLoginMap = new HashMap<>();
        //存储设备心跳时间
        Map<String, Long> heartMap = new HashMap<>();
        //存储影子数据
        Map<String, Map<String, Object>> shadowMap = new HashMap<>();
        for (XiotDevPropertyDto propertyDto : dataList) {
            updateHeartMap(lastLoginMap, heartMap, propertyDto);
            //实时数据key前缀
            String realDataPrefix = XiotDevConstant.getRedisDevicePropData(propertyDto.getTenantId(), propertyDto.getProductNo(), propertyDto.getDeviceNo()) + ":";
            //影子数据key
            String shadowDataKey = XiotDevConstant.getDeviceShadowData(propertyDto.getTenantId(), propertyDto.getDeviceNo());
            JSONObject shadowData = deviceService.getShadow(propertyDto.getTenantId(), propertyDto.getProductNo(), propertyDto.getDeviceNo());
            shadowMap.put(shadowDataKey, shadowData);
            propertyDto.getProperties().forEach((k, v) -> {
                String realData = v.toString();
                String realDataKey = realDataPrefix + k;
                if (v instanceof Map) {
                    Map<String, Object> map = (Map<String, Object>) v;
                    for (Map.Entry<String, Object> entry : map.entrySet()) {
                        String childValue = entry.getValue() + ":" + propertyDto.getTimestamp();
                        String childKey = realDataKey + ":" + entry.getKey();
                        rtdataMap.put(childKey, childValue);
                        metaDataService.shadowChildReport(shadowData, entry.getKey(), entry.getValue(), propertyDto.getTimestamp(), k);
                    }
                } else {
                    rtdataMap.put(realDataKey, realData + ":" + propertyDto.getTimestamp());
                    metaDataService.shadowReport(shadowData, k, v, propertyDto.getTimestamp());
                }
            });
        }
        List<RedisUtil.RedisBatchSetDto> rtdataBytes = new ArrayList<>();
        long keyRetailTime = 60L * 60 * 24 * 15;
        rtdataMap.forEach((k, v) -> rtdataBytes.add(new RedisUtil.RedisBatchSetDto(k.getBytes(), keyRetailTime, v.getBytes())));
        lastLoginMap.forEach((k, v) -> rtdataBytes.add(new RedisUtil.RedisBatchSetDto(k.getBytes(), -1, v.toString().getBytes())));
        heartMap.forEach((k, v) -> rtdataBytes.add(new RedisUtil.RedisBatchSetDto(k.getBytes(), keyRetailTime, v.toString().getBytes())));
        shadowMap.forEach((k, v) -> rtdataBytes.add(new RedisUtil.RedisBatchSetDto(k.getBytes(), keyRetailTime, redisUtil.valueSerializer().serialize(v))));
        redisUtil.batchSet(rtdataBytes);
    }

    @Override
    public void updateHeartData(List<? extends XiotDevCtrlDto> dataList) {
        //存储最后一次上报时间
        Map<String, Long> lastLoginMap = new HashMap<>();
        //存储设备心跳时间
        Map<String, Long> heartMap = new HashMap<>();
        for (XiotDevCtrlDto ctrlDto : dataList) {
            updateHeartMap(lastLoginMap, heartMap, ctrlDto);
        }
        List<RedisUtil.RedisBatchSetDto> rtdataBytes = new ArrayList<>();
        lastLoginMap.forEach((k, v) -> rtdataBytes.add(new RedisUtil.RedisBatchSetDto(k.getBytes(), -1, v.toString().getBytes())));
        heartMap.forEach((k, v) -> rtdataBytes.add(new RedisUtil.RedisBatchSetDto(k.getBytes(), 60L * 60 * 24 * 15, v.toString().getBytes())));
        redisUtil.batchSet(rtdataBytes);
    }

    private void updateHeartMap(Map<String, Long> lastLoginMap, Map<String, Long> heartMap, XiotDevCtrlDto ctrlDto) {
        //校验上报时间不能回退
        String key = XiotDevConstant.getDeviceLastLoginTime(ctrlDto.getTenantId(), ctrlDto.getDeviceNo());
        long value = ctrlDto.getTimestamp();
        //获取内存中的最大时间
        value = Math.max(value, lastLoginMap.getOrDefault(key, 0L));
        //比较 内存中的最大时间和redis中最大时间
        value = Math.max(value, Long.parseLong(Optional.ofNullable(redisTemplate.opsForValue().get(key)).orElse("0")));
        if(value > System.currentTimeMillis()){
            value = ctrlDto.getTimestamp();
        }
        lastLoginMap.put(key, value);
        //直接使用系统时间更新设备心跳时间，规避设备的时间不准的问题
        heartMap.put(XiotDevConstant.getDeviceHeartTime(ctrlDto.getTenantId(), ctrlDto.getDeviceNo()), System.currentTimeMillis());
    }

}
