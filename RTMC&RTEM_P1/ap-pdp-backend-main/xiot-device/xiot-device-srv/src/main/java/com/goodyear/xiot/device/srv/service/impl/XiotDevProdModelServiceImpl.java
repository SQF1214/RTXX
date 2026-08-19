package com.goodyear.xiot.device.srv.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdModelDto;
import com.goodyear.xiot.device.api.model.vo.XiotDevDeviceVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdModelDataMetric;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdModelDataVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdModelVo;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.XiotDevProdModel;
import com.goodyear.xiot.device.srv.mapper.XiotDevProdModelMapper;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevProdModelService;
import com.goodyear.xiot.device.srv.store.service.HisDataStorageEngine;
import com.goodyear.xiot.device.srv.store.service.IMetaDataService;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import com.goodyear.xiot.device.srv.util.RedisUtil;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

import javax.annotation.Resource;
import java.util.*;

/**
 * <p>
 * 产品物模型表 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-12-10
 */
@Lazy
@Service
public class XiotDevProdModelServiceImpl extends ServiceImpl<XiotDevProdModelMapper, XiotDevProdModel> implements XiotDevProdModelService {
    @Resource(name = "redisStringTemplate")
    RedisTemplate<String, String> redisTemplate;
    @Resource
    private XiotDevDeviceService xiotDevDeviceService;
    @Resource
    private RedisUtil redisUtil;
    @Resource
    private IMetaDataService iMetaDataService;
    @Resource
    private HisDataStorageEngine storageEngine;

    @Override
    public XiotDevProdModel getLatestProdModel(Long prodId) {
        QueryWrapper<XiotDevProdModel> qw = Wrappers.<XiotDevProdModel>query().eq("prodModel.prod_id", prodId).eq("prod.is_delete",DeviceConstant.NOT_DELETE);
        List<XiotDevProdModelDto> modelDtos = this.baseMapper.getPage(qw);
        XiotDevProdModel prodModel = new XiotDevProdModel();
        if (CollectionUtil.isEmpty(modelDtos)) return null;
        BeanUtils.copyProperties(modelDtos.get(0), prodModel);
        return prodModel;
    }

    @Override
    public XiotDevProdModel getLatestProdModel(String tenantId, String prodNo) {
        QueryWrapper<XiotDevProdModel> qw = Wrappers.<XiotDevProdModel>query()
                .eq("prod.tenant_id", tenantId)
                .eq("prod.prod_no", prodNo)
                .eq("prod.is_delete",DeviceConstant.NOT_DELETE);
        List<XiotDevProdModelDto> modelDtos = this.baseMapper.getPage(qw);
        XiotDevProdModel prodModel = new XiotDevProdModel();
        if (CollectionUtil.isEmpty(modelDtos)) return null;
        BeanUtils.copyProperties(modelDtos.get(0), prodModel);
        return prodModel;
    }

    @Override
    public List<XiotDevProdModelDataVo> getByDevIds(ArrayList<Long> devIds) {
        /**
         * 租户ID：产品No:设备No: 物模型名称：物模型值
         *
         */
        List<XiotDevProdModelDataVo> data = new ArrayList<>();
        for (Long devId : devIds) {
            XiotDevDeviceVo deviceVo = xiotDevDeviceService.findById(devId);
            Assert.notNull(deviceVo, "查找的设备为空，业务异常");
            String prefix = XiotDevConstant.getRedisDevicePropData(BizContext.getTenantIdAsString(),deviceVo.getProdInfo().getProdNo(), deviceVo.getDevNo()) + ":";
            //获取指定设备下所有的key **包括第二层级目录
            Set<String> keys = redisUtil.getMatchKeys(prefix + "**");
            XiotDevProdModelDataVo xiotDevProdModelDataVo = new XiotDevProdModelDataVo();
            List<XiotDevProdModelDataMetric> xiotDevProdModelDataMetrics = new ArrayList<>();
            Map<String, JSONObject> structMap = new HashMap<>();
            for (String redisKey : keys) {
                String sign = redisKey.substring(redisKey.indexOf(prefix) + prefix.length());
                //如果是子属性，获取父metric
                if (sign.contains(":")) {
                    String[] childMetricArray = sign.split(":");
                    JSONObject jsonStruct;
                    if (structMap.containsKey(childMetricArray[0])) {
                        jsonStruct = structMap.get(childMetricArray[0]);
                    } else {
                        jsonStruct = new JSONObject();
                        structMap.put(childMetricArray[0], jsonStruct);
                    }
                    String[] resultArray = Objects.requireNonNull(redisTemplate.opsForValue().get(redisKey)).split(":");
                    jsonStruct.put(childMetricArray[1], resultArray[0]);

                } else {
                    XiotDevProdModelDataMetric xiotDevProdModelDataMetric = new XiotDevProdModelDataMetric();
                    String[] resultArray = Objects.requireNonNull(redisTemplate.opsForValue().get(redisKey)).split(":");
                    xiotDevProdModelDataMetric.setModelKey(sign);
                    xiotDevProdModelDataMetric.setModelValue(resultArray[0]);
                    xiotDevProdModelDataMetric.setTime(resultArray[1]);
                    xiotDevProdModelDataMetrics.add(xiotDevProdModelDataMetric);
                }
            }
            structMap.forEach((k, v) -> {
                XiotDevProdModelDataMetric xiotDevProdModelDataMetric = new XiotDevProdModelDataMetric();
                xiotDevProdModelDataMetric.setModelKey(k);
                xiotDevProdModelDataMetric.setModelValue(v);
                xiotDevProdModelDataMetrics.add(xiotDevProdModelDataMetric);
            });
            xiotDevProdModelDataVo.setXiotDevDeviceVo(deviceVo);
            xiotDevProdModelDataVo.setModelDataMetrics(xiotDevProdModelDataMetrics);
            data.add(xiotDevProdModelDataVo);
        }
        return data;
    }

    @Override
    public XiotDevProdModel addProdModel(XiotDevProdModelVo xiotDevProdModelVo, String prodNo) {
        //检测物模型是否包含重复sign
        String checkResult = ProdUtils.checkModel(xiotDevProdModelVo.getProdId(), xiotDevProdModelVo.getProdModel());
        if (StrUtil.isNotBlank(checkResult)) throw new IllegalArgumentException("物模型定义错误：" + checkResult);
        //保存物模型
        XiotDevProdModel modelDto = new XiotDevProdModel();
        BeanUtils.copyProperties(xiotDevProdModelVo, modelDto);
        modelDto.setVerNo(new Date().toString());
        modelDto.setVerRemark(new Date() +"发布版本");
        modelDto.insertOrUpdate();
        //更新物模型缓存
        String tenantId = BizContext.getTenantId().toString();
        iMetaDataService.updateMetaData(tenantId, prodNo, modelDto.getProdModel());
        //注册物模型
        storageEngine.registerMetaData(BizContext.getTenantIdAsString(), prodNo);
        return modelDto;
    }

    @Override
    public XiotDevProdModelVo getInitProdModel(Long prodId, String prodNo, String storePolicy) {
        JSONObject metaData = JSONObject.parseObject("{\"profiles\":{},\"services\":[],\"properties\":[],\"events\":[]}");
        metaData.getJSONObject(MetaDataConstant.METADATA_TYPE_PROFILES);
        JSONObject profiles = new JSONObject();
        profiles.put("productKey", prodNo);
        profiles.put("version", "0.0.1");
        profiles.put(MetaDataConstant.MODEL_STORE_POLICY, StrUtil.isBlankIfStr(storePolicy) ? DeviceConstant.DEFAULT_STORE_POLICY : storePolicy);
        metaData.put(MetaDataConstant.METADATA_TYPE_PROFILES, profiles);
        XiotDevProdModelVo modelVo = new XiotDevProdModelVo();
        modelVo.setProdId(prodId);
        modelVo.setProdModel(metaData.toJSONString());
        modelVo.setVerNo("0.0.1");
        modelVo.setVerRemark("拷贝版本");
        return modelVo;

    }

}
