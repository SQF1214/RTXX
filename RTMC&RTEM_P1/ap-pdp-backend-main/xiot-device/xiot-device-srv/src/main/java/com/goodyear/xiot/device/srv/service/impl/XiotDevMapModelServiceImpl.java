package com.goodyear.xiot.device.srv.service.impl;

import cn.hutool.core.lang.Assert;
import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevMapModelService;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.api.model.dto.XiotDevMapModelDto;
import com.goodyear.xiot.device.api.model.vo.MapDevModelDataRespVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevDeviceVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevMapModelAddVo;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevMapModel;
import com.goodyear.xiot.device.srv.entity.XiotDevRegion;
import com.goodyear.xiot.device.srv.entity.XiotDevRegionDevice;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevMapModelMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevRegionDeviceMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevRegionMapper;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevMapModelService;
import com.goodyear.xiot.device.srv.util.IHisDataStoragePolicyUtil;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author goodyear
 * @since 2021-01-18
 */
@Lazy
@Service
@Transactional(rollbackFor = Exception.class)
public class XiotDevMapModelServiceImpl extends ServiceImpl<XiotDevMapModelMapper, XiotDevMapModel> implements XiotDevMapModelService {
    @Resource
    private XiotDevDeviceService deviceService;
    @Resource
    private XiotDevRegionDeviceMapper regionDeviceMapper;
    @Resource
    private IHisDataStoragePolicyUtil policyUtil;
    @Resource
    private XiotDevRegionMapper regionMapper;
    @Resource
    private XiotDevDeviceMapper deviceMapper;
    @Resource
    private ProdUtils prodUtils;

    @Override
    public List<XiotDevMapModel> getDeviceModelByDevId(Long devId) {
        QueryWrapper<XiotDevMapModel> queryWrapper = new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotDevMapModel::getDevId, devId);
        return this.list(queryWrapper);
    }

    @Override
    public void coverModelList(Long devId, List<XiotDevMapModelDto> modelList) {
        //删除旧的
        removeModelListByDevId(devId);
        //添加新的
        if (CollectionUtils.isNotEmpty(modelList)) {
            List<XiotDevMapModel> addModelList = new ArrayList<>();
            for (XiotDevMapModelDto modelVo : modelList) {
                XiotDevMapModel model = new XiotDevMapModel();
                model.setDevId(devId);
                model.setSign(modelVo.getSign());
                model.setName(modelVo.getName());
                addModelList.add(model);
            }
            this.saveBatch(addModelList);
        }
    }

    @Override
    public void removeModelListByDevId(Long devId) {
        QueryWrapper<XiotDevMapModel> deleteWrapper = new QueryWrapper<>();
        deleteWrapper.lambda().eq(XiotDevMapModel::getDevId, devId);
        this.remove(deleteWrapper);
    }

    @Override

    public void updateDeviceLocation(XiotDevMapModelAddVo devDeviceVo) {
        //判断设备是否存在
        XiotDevDevice device = deviceMapper.selectById(devDeviceVo.getDevId());
        Assert.notNull(device, "设备未找到，无法绑定");
        //更新位置和备注
        UpdateWrapper<XiotDevDevice> uw = new UpdateWrapper<>();
        uw.lambda().set(CharSequenceUtil.isNotBlank(devDeviceVo.getPosition()), XiotDevDevice::getPosition, devDeviceVo.getPosition())
                .set(XiotDevDevice::getPosRemark, devDeviceVo.getPosRemark())
                .eq(XiotDevDevice::getId, devDeviceVo.getDevId());
        deviceService.update(uw);
        //覆盖历史属性
        coverModelList(devDeviceVo.getDevId(), devDeviceVo.getModuleList());
    }

    @Override
    public void addDeviceLocation(XiotDevMapModelAddVo devDeviceVo) {
        updateDeviceLocation(devDeviceVo);
        //判断区域是否存在
        XiotDevRegion region = regionMapper.selectById(devDeviceVo.getRegionId());
        Assert.notNull(region, "区域未找到，无法绑定");
        //判断设备是否存在
        XiotDevDevice device = deviceMapper.selectById(devDeviceVo.getDevId());
        Assert.notNull(device, "设备未找到，无法绑定");
        XiotDevRegionDevice regionDevice = regionDeviceMapper.selectOne(Wrappers.<XiotDevRegionDevice>lambdaQuery().eq(XiotDevRegionDevice::getDeviceId, devDeviceVo.getDevId()));
        Assert.isNull(regionDevice, "设备已被绑定，请检查");
        //绑定设备
        regionDevice = new XiotDevRegionDevice();
        regionDevice.setRegionId(devDeviceVo.getRegionId());
        regionDevice.setDeviceId(devDeviceVo.getDevId());
        regionDevice.insert();
    }

    @Override
    public void removeDeviceLocation(Long devId) {
        //更新位置和备注
        deviceService.update(Wrappers.<XiotDevDevice>lambdaUpdate().eq(XiotDevDevice::getId, devId).set(XiotDevDevice::getPosition, null).set(XiotDevDevice::getPosRemark, null));
        //删除区域设备关联
        LambdaQueryWrapper<XiotDevRegionDevice> qw = Wrappers.<XiotDevRegionDevice>lambdaQuery().eq(XiotDevRegionDevice::getDeviceId, devId);
        regionDeviceMapper.delete(qw);
        removeModelListByDevId(devId);
    }

    /**
     * 新版修改成从物模型配置中获取地图上要展示的属性值
     * 即同类设备查看的属性是一致的
     *
     * @param devId
     * @return
     */
    @Override
    public List<MapDevModelDataRespVo> getDevModelsData(Long devId) {
        String tenantId = BizContext.getTenantIdAsString();
        XiotDevDeviceVo deviceVo = deviceService.findById(devId);
        Assert.notNull(deviceVo, "查找的设备为空，无法显示数据 id={}", devId);
        List<String> signList = new ArrayList<>();
        List<JSONObject> properties = prodUtils.getModelProperties(tenantId, deviceVo.getProdInfo().getProdNo());
        for (JSONObject modelProperty : properties) {
            Boolean showInMap = modelProperty.getBoolean(MetaDataConstant.PROPERTY_SHOW_IN_MAP);
            if (showInMap != null && showInMap) {
                signList.add(modelProperty.getString(MetaDataConstant.MODEL_METRIC));
            }
        }
        return policyUtil.getStoragePolicy(tenantId, deviceVo.getProdInfo().getProdNo()).
                getDevDataForMap(tenantId, deviceVo.getProdInfo().getProdNo(), deviceVo.getDevNo(), signList);

        /*//以前从es里面取，现改为从redis里面取最后一条的最新值
        List<MapDevModelDataRespVo> result = new ArrayList<>();
        //保存次新的数据
        List<MapDevModelDataRespVo> result2 = new ArrayList<>();
        //1. 获取心跳的时间戳，拿到最新上报的时间
        String latestTimestamp = redisTemplate.opsForValue().get(XiotDevConstant.getDeviceLastLoginTime(tenantId, deviceVo.getDevNo()));
        if (latestTimestamp != null) {
            //2. 从最新值里面筛选时间戳=最新时间戳的数据
            Map<String, JSONObject> metricCacheMap = prodUtils.getModelPropMetricCache(properties.stream());
            for (String sign : signList) {
                if (sign.equals(ZSConstant.Y0000H) || sign.equals(ZSConstant.Y0000Z)) continue;
                String key = XiotDevConstant.getRedisDevicePropData(tenantId, deviceVo.getProdInfo().getProdNo(), deviceVo.getDevNo() + ":" + sign);
                String value = redisTemplate.opsForValue().get(key);
                if (value != null) {
                    String[] split = value.split(":");
                    String timestamp = split[1];
                    MapDevModelDataRespVo respVo = new MapDevModelDataRespVo();
                    JSONObject currentSign = metricCacheMap.get(sign);
                    respVo.setMetric(sign);
                    respVo.setType(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE));
                    respVo.setItemName(currentSign.getString(MetaDataConstant.MODEL_NAME));
                    if (MetaDataConstant.METADATA_DATATYPE_TIME.equals(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE))) {
                        String format = currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS).getString("format");
                        DateTimeFormatter oldFor = DateTimeFormatter.ofPattern(format);
                        DateTimeFormatter newFor = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                        respVo.setValue1(LocalDateTime.parse(split[0], oldFor).format(newFor));
                    } else {
                        respVo.setValue1(split[0]);
                    }
                    respVo.setUnit(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS).getString(MetaDataConstant.MODEL_UNIT));
                    respVo.setUnit(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS).getString(MetaDataConstant.MODEL_UNIT));
                    respVo.setTimestamp1(Long.parseLong(timestamp));
                    //匹配最新时间戳，加入到结果集
                    if (timestamp.equals(latestTimestamp)) {
                        result.add(respVo);
                    }
                    result2.add(respVo);
                } else {
                    //value为空的将值设置为空
                    MapDevModelDataRespVo respVo = new MapDevModelDataRespVo();
                    JSONObject currentSign = metricCacheMap.get(sign);
                    respVo.setMetric(sign);
                    respVo.setType(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE));
                    respVo.setItemName(currentSign.getString(MetaDataConstant.MODEL_NAME));
                    respVo.setUnit(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS).getString(MetaDataConstant.MODEL_UNIT));
                    result.add(respVo);
                    result2.add(respVo);
                }
            }
            //防止时间倒回，有数据到达时间不一样
            if (result.size() == 0) {
                //取次新的数据
                return result2;
            }else {
                long count = result.stream().filter(e -> e.getValue1() == null).count();
                if(count==result.size()) return result2;
            }
        }
        return result;*/
    }

}
