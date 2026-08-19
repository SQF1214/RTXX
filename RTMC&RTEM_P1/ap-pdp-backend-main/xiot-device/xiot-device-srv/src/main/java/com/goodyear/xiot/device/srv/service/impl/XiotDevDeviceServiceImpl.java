package com.goodyear.xiot.device.srv.service.impl;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONException;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.api.model.dto.*;
import com.goodyear.xiot.device.api.model.vo.*;
import com.goodyear.xiot.device.srv.entity.*;
import com.goodyear.xiot.device.srv.mapper.*;
import com.goodyear.xiot.device.srv.service.*;
import com.goodyear.xiot.device.srv.util.*;
import com.goodyear.xiot.system.constant.XiotSystemConstant;
import com.mysql.cj.util.StringUtils;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.com.protocal.message.property.PropertySetMessage;
import com.goodyear.xiot.com.protocal.message.service.ServiceCallMessage;
import com.goodyear.xiot.device.api.exception.DevErrorCodeEnum;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.api.model.dto.*;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropSetReplyDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevSrvCallReplyDto;
import com.goodyear.xiot.device.api.model.vo.*;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.constant.ZSConstant;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.config.datasource.DataSourceTransactional;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.config.rpc.AbstractQueueRpcSupport;
import com.goodyear.xiot.device.srv.emq.service.MqttUserService;
import com.goodyear.xiot.device.srv.entity.*;
import com.goodyear.xiot.device.srv.mapper.*;
import com.goodyear.xiot.device.srv.service.*;
import com.goodyear.xiot.device.srv.store.job.TimeData;
import com.goodyear.xiot.device.srv.store.service.HisDataStorageEngine;
import com.goodyear.xiot.device.srv.util.*;
import com.goodyear.xiot.device.srv.web.share.vo.DeviceHistoryShareResVo;
import com.goodyear.xiot.device.srv.web.share.vo.ZHDeviceShareVo;
import com.goodyear.xiot.system.constant.XiotSystemConstant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;
import org.springframework.web.context.request.async.DeferredResult;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * <p>
 * 设备表 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
@Lazy
@Service
@Slf4j
public class XiotDevDeviceServiceImpl extends ServiceImpl<XiotDevDeviceMapper, XiotDevDevice> implements XiotDevDeviceService {
    /* 校验时间戳全为数字*/
    private static final String NUMBER_PATTERN = "^\\d*$";
    @Resource
    private XiotDevDeviceMapper deviceMapper;
    @Resource
    private XiotDevDeviceService deviceService;
    @Resource
    private XiotDevPermsService xiotDevPermsService;
    @Resource
    private XiotDevRegionDeviceMapper regionDeviceMapper;
    @Resource
    private XiotDevRegionMapper regionMapper;
    @Resource
    private XiotDevPermsService permsService;
    @Resource
    private XiotDevTagRelService tagRelService;
    @Resource
    private IHisDataStoragePolicyUtil policyUtil;
    @Resource(name = "redisStringTemplate")
    private RedisTemplate<String, String> redisTemplate;
    @Resource
    private RedisUtil redisUtil;
    @Resource
    private ProdUtils prodUtils;
    @Resource(name = "serviceRpc")
    private AbstractQueueRpcSupport<XiotDevSrvCallReplyDto> srvRpc;
    @Resource(name = "propertyRpc")
    private AbstractQueueRpcSupport<XiotDevPropSetReplyDto> propRpc;
    @Resource
    private XiotDevMapModelService mapModelService;
    @Resource
    private XiotDevProdService prodService;
    @Resource
    private MqttUserService mqttUserService;
    @Resource
    private HisDataStorageEngine storageEngine;
    @Resource
    private PsMonitorRangeService rangeService;
    @Resource
    private XiotDevServiceLogMapper serviceLogMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addDevice(List<DeviceAddVo> deviceAddVoList) {
        deviceAddVoList.forEach(this::addDevice);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DataSourceTransactional(transactionManagers = {"dataSourceTransactionManager", "emqTransactionManager"})
    public XiotDevDevice addDevice(DeviceAddVo deviceVo) {
        //判断产品是否存在
        prodUtils.validateProduct(deviceVo.getProdId());
        //判断点位是否存在
//        String pos = prodUtils.validatePos(deviceVo.getPosId());
//        deviceVo.setPosId(pos);
        //判断设备编码/设备名称是否重复
        validate(deviceVo.getDevNo(), deviceVo.getDevName());
        //判断网关设备是否存在
        if (deviceVo.getGatewayId() != null) {
            XiotDevDevice gatewayDevice = this.getById(deviceVo.getGatewayId());
            Assert.notNull(gatewayDevice, "网关设备不存在，无法添加子设备");
        }

        XiotDevDevice deviceDto = new XiotDevDevice();
        BeanUtils.copyProperties(deviceVo, deviceDto);
        //插入设备表
        deviceDto.setTenantId(BizContext.getTenantId());
        deviceDto.setIsDelete(DeviceConstant.NOT_DELETE);
//        deviceMapper.insert(deviceDto);
        XiotDevDevice xiotDevDevice = deviceMapper.selectOneByDevNo(deviceDto.getDevNo());
        if (ObjectUtil.isNotNull(xiotDevDevice)) {
            //存在相同的devNo,更新，否则插入
            deviceDto.setId(xiotDevDevice.getId());
            deviceMapper.recoverDev(xiotDevDevice);
            deviceMapper.updateById(deviceDto);

        }else {
            deviceMapper.insert(deviceDto);
            //插入权限表
            permsService.userBindDevice(deviceDto.getId(), BizContext.getUserId());
        }

        //插入区域设备关联表
        if (deviceVo.getRegionId() != null) {
            //判断区域是否存在
            XiotDevRegion devRegion = regionMapper.selectById(deviceVo.getRegionId());
            Assert.notNull(devRegion, "区域不存在，无法绑定设备到区域");
            XiotDevRegionDevice regionDevice = new XiotDevRegionDevice();
            regionDevice.setDeviceId(deviceDto.getId());
            regionDevice.setRegionId(deviceVo.getRegionId());
            regionDevice.insert();
        }
        //插入mqtt权限表
        addMqttUser(deviceVo);
        return deviceDto;
    }

    @Override
    public R<DeviceUpdateVo> updateDevice(DeviceUpdateVo updateVo) {
        //1. 校验devName不重复
        if (StrUtil.isBlankIfStr(updateVo.getDevName())) {
            List<XiotDevDevice> list = this.baseMapper.selectList(Wrappers.<XiotDevDevice>lambdaQuery()
                    .eq(XiotDevDevice::getDevName, updateVo.getDevName()));
            if (list.size() == 1 && !list.get(0).getId().equals(updateVo.getDevId())) {
                return new R<>(R.FAIL, "设备名称不可重复", updateVo);
            }
        }
        //2. mqtt设备需要去emq的表修改devKey
        updateMqttUser(updateVo);
        //修改设备表
        LambdaUpdateWrapper<XiotDevDevice> uw = Wrappers.<XiotDevDevice>lambdaUpdate()
                .set(StrUtil.isNotBlank(updateVo.getDevName()), XiotDevDevice::getDevName, updateVo.getDevName())
                .set(StrUtil.isNotBlank(updateVo.getPosition()), XiotDevDevice::getPosition, updateVo.getPosition())
                .set(StrUtil.isNotBlank(updateVo.getPosId()), XiotDevDevice::getPosId, updateVo.getPosId())
                .set(StrUtil.isNotBlank(updateVo.getExtraFields()), XiotDevDevice::getExtraFields, updateVo.getExtraFields())
                .set(StrUtil.isNotBlank(updateVo.getAssetCode()), XiotDevDevice::getAssetCode, updateVo.getAssetCode())
                .set(StrUtil.isNotBlank(updateVo.getDevAccessMode()), XiotDevDevice::getDevAccessMode, updateVo.getDevAccessMode())
                .set(StrUtil.isNotBlank(updateVo.getSimNum()), XiotDevDevice::getSimNum, updateVo.getSimNum())
                .set(StrUtil.isNotBlank(updateVo.getOperator()), XiotDevDevice::getOperator, updateVo.getOperator())
                .set(XiotDevDevice::getReportDate, updateVo.getReportDate())
                .set(updateVo.getIsLj() != null, XiotDevDevice::getIsLj, updateVo.getIsLj())
                .eq(XiotDevDevice::getId, updateVo.getDevId());
        this.update(uw);
        return new R<>(R.SUCCESS, "【修改设备】成功", updateVo);

    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DataSourceTransactional(transactionManagers = {"dataSourceTransactionManager", "emqTransactionManager"})
    public void deleteDevice(Long id) {
        //判断是否存在子设备
        int childrenCount = this.count(Wrappers.<XiotDevDevice>lambdaQuery().eq(XiotDevDevice::getGatewayId, id));
        Assert.isTrue(childrenCount == 0, "存在网关子设备,无法删除");
        //判断区域下面是否有绑定
        Integer regionDeviceCount = regionDeviceMapper.selectCount(Wrappers.<XiotDevRegionDevice>lambdaQuery().eq(XiotDevRegionDevice::getDeviceId, id));
        Assert.isTrue(regionDeviceCount == 0, "存在区域绑定设备，无法删除");
        XiotDevDeviceVo device = findById(id);
        //删除设备
        deviceMapper.deleteById(id);
        //删除设备对应权限
        xiotDevPermsService.unbindDevice(XiotDevConstant.DEV_PERM_TYPE_USER, BizContext.getUserId(), XiotDevConstant.DEV_PERM_TYPE_DEVICE, Collections.singletonList(id));
        //删除标签关联信息
        tagRelService.remove(Wrappers.<XiotDevTagRel>lambdaQuery().eq(XiotDevTagRel::getDevId, id));
        //删除mapModel
        mapModelService.remove(Wrappers.<XiotDevMapModel>lambdaQuery().eq(XiotDevMapModel::getDevId, id));
        //删除mqtt用户
        deleteMqttUser(device);
    }

    private void addMqttUser(DeviceAddVo deviceVo) {
        XiotDevProd prod = prodService.getById(deviceVo.getProdId());
        //mqtt 一机一密插入mqtt用户表
        if (DeviceConstant.MQTT_NETWORK_TYPE == prod.getNetworkType()) {
            Assert.notNull(prod.getVerifyType(), () -> {
                log.error("mqtt产品添加设备异常：验证类型为空，请检查");
                return "系统错误";
            });
            if (DeviceConstant.MQTT_VERIFY_TYPE_BY_DEV == prod.getVerifyType()) {
                Assert.isTrue(CharSequenceUtil.isNotBlank(deviceVo.getDevNo()), "设备编码不能为空");
                Assert.isTrue(CharSequenceUtil.isNotBlank(deviceVo.getDevKey()), "添加mqtt一机一密的产品的设备，要求输入设备密钥");
                mqttUserService.addOrUpdateNormalUser(prod.getProdNo() + "_" + deviceVo.getDevNo(), deviceVo.getDevKey(), deviceVo.getSalt());
            }
        }
    }

    private void updateMqttUser(DeviceUpdateVo updateVo) {
        XiotDevDeviceDto deviceDto = deviceMapper.findById(updateVo.getDevId());
        //mqtt 一机一密插入mqtt用户表
        if (DeviceConstant.MQTT_NETWORK_TYPE == deviceDto.getProdInfo().getNetworkType()) {
            Assert.notNull(deviceDto.getProdInfo().getVerifyType(), () -> {
                log.error("mqtt产品添加设备异常：验证类型为空，请检查");
                return "系统错误";
            });
            if (DeviceConstant.MQTT_VERIFY_TYPE_BY_DEV == deviceDto.getProdInfo().getVerifyType()) {
                if (CharSequenceUtil.isNotBlank(updateVo.getDevKey())) {
                    mqttUserService.addOrUpdateNormalUser(deviceDto.getProdInfo().getProdNo() + "_" + deviceDto.getDevNo(), updateVo.getDevKey(), updateVo.getSalt());
                }
            }
        }
    }

    private void deleteMqttUser(XiotDevDeviceVo device) {
        if (device != null && device.getProdInfo() != null) {
            XiotDevProdDto prod = device.getProdInfo();
            if (DeviceConstant.MQTT_NETWORK_TYPE == prod.getNetworkType()) {
                Assert.notNull(prod.getVerifyType(), () -> {
                    log.error("mqtt产品删除设备异常：验证类型为空，请检查");
                    return "系统错误";
                });
                if (prod.getVerifyType() == DeviceConstant.MQTT_VERIFY_TYPE_BY_DEV) {
                    mqttUserService.deleteMqttUser(prod.getProdNo() + "_" + device.getDevNo());
                }
            }
        }
    }

    @Override
    public Map<String, Integer> getStatus(UserDomain domain, Long userOrGroupId, String userType) {
        Map<String, Integer> map = new HashMap<>();
        List<Long> devIdList;
        if (userOrGroupId != null) {
            if (XiotDevConstant.DEV_PERM_TYPE_USER.equals(userType)) {
                devIdList = permsService.getDevIdList(XiotDevConstant.DEV_PERM_TYPE_USER, userOrGroupId, XiotDevConstant.DEV_PERM_TYPE_DEVICE);
            } else if (XiotDevConstant.DEV_PERM_TYPE_USERGROUP.equals(userType)) {
                devIdList = permsService.getDevIdList(XiotDevConstant.DEV_PERM_TYPE_USERGROUP, userOrGroupId, XiotDevConstant.DEV_PERM_TYPE_DEVICE);
            } else {
                throw new BusinessException(DevErrorCodeEnum.WRONG_USER_TYPE);
            }
        } else {
            //获取权限列表
            devIdList = permsService
                    .getPermList(XiotDevConstant.DEV_PERM_TYPE_DEVICE, domain);
        }
        if (CollectionUtils.isEmpty(devIdList)) {
            map.put("deviceAmount", 0);
            map.put("deviceActivatedAmount", 0);
            map.put("deviceOnlineAmount", 0);
            //离线已激活
            map.put("deviceOfflineAmount", 0);
            //离线未激活
            map.put("devicePassiveAmount", 0);
            return map;
        }
        int deviceAmount = count(Wrappers.<XiotDevDevice>lambdaQuery().in(XiotDevDevice::getId, devIdList));
        int deviceActivatedAmount = count(Wrappers.<XiotDevDevice>lambdaQuery().eq(XiotDevDevice::getIsEnabled, true).in(XiotDevDevice::getId, devIdList));
        int deviceOnlineAmount = count(Wrappers.<XiotDevDevice>lambdaQuery().eq(XiotDevDevice::getStatus, DeviceConstant.ONLINE).in(XiotDevDevice::getId, devIdList));
        int deviceOfflineAmount = count(Wrappers.<XiotDevDevice>lambdaQuery().eq(XiotDevDevice::getStatus, DeviceConstant.OFFLINE).eq(XiotDevDevice::getIsEnabled, true).in(XiotDevDevice::getId, devIdList));
        int devicePassiveAmount = count(Wrappers.<XiotDevDevice>lambdaQuery().eq(XiotDevDevice::getStatus, DeviceConstant.OFFLINE).eq(XiotDevDevice::getIsEnabled, false).in(XiotDevDevice::getId, devIdList));
        map.put("deviceAmount", deviceAmount);
        map.put("deviceActivatedAmount", deviceActivatedAmount);
        map.put("deviceOnlineAmount", deviceOnlineAmount);
        map.put("deviceOfflineAmount", deviceOfflineAmount);
        map.put("devicePassiveAmount", devicePassiveAmount);
        return map;
    }

    @Override
    public Page<XiotDevDeviceVo> getGatewayDevice(Page<XiotDevDeviceDto> page, XiotDevDeviceVo xiotDevDeviceVo, UserDomain domain) {
        //获取权限列表
        List<Long> permIdList = permsService
                .getPermList(XiotDevConstant.DEV_PERM_TYPE_DEVICE, domain);
        if (permIdList.isEmpty()) {
            return new Page<>(page.getCurrent(), page.getSize());
        }
        QueryWrapper<XiotDevDevice> qw = new QueryWrapper<>();
        //获取网关子设备类型，且挂载父级
        qw.eq("prod.node_type", DeviceConstant.GATEWAY_CHILDREN_DEVICE)
                .eq(xiotDevDeviceVo.getProdTypeId() != null, "prod_type_id", xiotDevDeviceVo.getProdTypeId())
                .like(!StringUtils.isNullOrEmpty(xiotDevDeviceVo.getDevName()), "dev_name", xiotDevDeviceVo.getDevName())
                .isNull("gateway_id")
                .in("id", permIdList)
                .eq("is_delete", DeviceConstant.NOT_DELETE);

        return getPage(page, qw);
    }

    @Override
    public Page<DevicePageMapModelVo> pageMapModelDevice(Page<DevicePageMapModelVo> page, XiotDevDeviceVo queryVo, UserDomain domain) {
        //获取标签筛选id
        Set<Long> tagDevIdList = tagRelService.getDevOrProdIdQuery(queryVo.getTagId(), XiotDevConstant.DEV_PERM_TYPE_DEVICE);
        if (CollectionUtils.isNotEmpty(queryVo.getTagId()) && CollectionUtils.isEmpty(tagDevIdList)) {
            return new Page<>(page.getCurrent(), page.getSize());
        }
        QueryWrapper<XiotDevDevice> qw = new QueryWrapper<>();
        //地图上默认只展示已激活的设备
        qw.eq("is_enabled", DeviceConstant.IS_ENABLED);
        if (queryVo.getMonitorRangeId() != null) {
            Set<PsMonitorRange> temp = rangeService.getChildRange(queryVo.getMonitorRangeId());
            Set<Long> rangeIds = temp.stream().map(PsMonitorRange::getMonitorRangeId).collect(Collectors.toSet());
            if (rangeIds.size() == 0) return new Page<>(page.getCurrent(), page.getSize());
            qw.in("pos.monitor_range_id", rangeIds);
        }
        qw.eq(queryVo.getProdId() != null, "prod.prod_id", queryVo.getProdId())
                .in(CollectionUtils.isNotEmpty(tagDevIdList), "device.id", tagDevIdList)
                .and(queryVo.getType() != null && queryVo.getType() != 0, t -> {
                    String type = queryVo.getType() + "";
                    switch (type) {
                        case DeviceConstant.ONLINE:
                        case DeviceConstant.OFFLINE:
                            t.eq("status", queryVo.getType());
                            break;
                        case DeviceConstant.ALARM:
                            t.isNotNull("event_id");
                            break;
                        default:
                            t.eq("status", 1);
                            break;
                    }
                })
                .eq("device.is_delete", DeviceConstant.NOT_DELETE)
                .and(StrUtil.isNotBlank(queryVo.getDevName()), t -> t.like("dev_name", queryVo.getDevName())
                        .or()
                        .like("pos_name", queryVo.getDevName()));
        //加入权限过滤
        permsService.addPermSelect(qw, domain, "id");
        return this.baseMapper.pageMapModelDevice(page, qw, domain.getTenantId(), permsService.isTenant(domain) ? null : domain.getUserId());

    }

    @Override
    public Page<XiotDevDeviceVo> pageDevice(Page<XiotDevDeviceDto> page, XiotDevDeviceVo queryVo, UserDomain domain) {
        //获取标签筛选id
        Set<Long> tagDevIdList = tagRelService.getDevOrProdIdQuery(queryVo.getTagId(), XiotDevConstant.DEV_PERM_TYPE_DEVICE);
        if (CollectionUtils.isNotEmpty(queryVo.getTagId()) && CollectionUtils.isEmpty(tagDevIdList)) {
            return new Page<>(page.getCurrent(), page.getSize());
        }

        QueryWrapper<XiotDevDevice> qw = new QueryWrapper<>();
        if (queryVo.getMonitorRangeId() != null) {
            Set<PsMonitorRange> temp = rangeService.getChildRange(queryVo.getMonitorRangeId());
            Set<Long> rangeIds = temp.stream().map(PsMonitorRange::getMonitorRangeId).collect(Collectors.toSet());
            if (rangeIds.size() == 0) return new Page<>(page.getCurrent(), page.getSize());
            qw.in("monitor_range_id", rangeIds);
        }
        qw.like(StrUtil.isNotBlank(queryVo.getPosId()), "pos_id", queryVo.getPosId())
                .like(StrUtil.isNotBlank(queryVo.getDeviceCompany()), "deviceCompany", queryVo.getDeviceCompany())
                .eq(queryVo.getProdTypeId() != null, "prod_type_id", queryVo.getProdTypeId())
                .eq(queryVo.getProdId() != null, "prod_id", queryVo.getProdId())
                .eq(queryVo.getGatewayId() != null, "gateway_id", queryVo.getGatewayId())
                .in(CollectionUtils.isNotEmpty(queryVo.getSystemtypeForRes()), "systemtype", queryVo.getSystemtypeForRes())
                .isNotNull(queryVo.getHavePosId() != null && queryVo.getHavePosId(), "pos_id")
                .in(CollectionUtils.isNotEmpty(queryVo.getDevIdList()), "id", queryVo.getDevIdList())
                .like(StrUtil.isNotBlank(queryVo.getDevNo()), "dev_no", queryVo.getDevNo())
                .and(StrUtil.isNotBlank(queryVo.getDevName()), t -> t.like("dev_name", queryVo.getDevName())
                        .or()
                        .like("pos_name", queryVo.getDevName()))
                .in(CollectionUtils.isNotEmpty(tagDevIdList), "id", tagDevIdList)
                .between(queryVo.getReportDateStart() != null && queryVo.getReportDateEnd() != null, "report_date", queryVo.getReportDateStart(), queryVo.getReportDateEnd())
                .eq("is_delete", DeviceConstant.NOT_DELETE)
                .like(StrUtil.isNotBlank(queryVo.getMonitorObj()),"monitor_obj",queryVo.getMonitorObj());
        //加入权限过滤
        permsService.addPermSelect(qw, domain, "id");
        return getPage(page, qw);
    }

    @Override
    public List<DeviceExportDto> getExportDevice(XiotDevDeviceVo queryVo, UserDomain domain) {
        String tenantId = BizContext.getTenantIdAsString();
        QueryWrapper<XiotDevDevice> qw = new QueryWrapper<>();
        qw.like(StrUtil.isNotBlank(queryVo.getPosId()), "pos.pos_id", queryVo.getPosId())
                .like(StrUtil.isNotBlank(queryVo.getDeviceCompany()), "device.deviceCompany", queryVo.getDeviceCompany())
                .eq(queryVo.getProdId() != null, "device.prod_id", queryVo.getProdId())
                .like(StrUtil.isNotBlank(queryVo.getDevNo()), "device.dev_no", queryVo.getDevNo())
                .in(CollectionUtils.isNotEmpty(queryVo.getDevIdList()), "device.id", queryVo.getDevIdList())
                .and(StrUtil.isNotBlank(queryVo.getDevName()), t -> t.like("device.dev_name", queryVo.getDevName())
                        .or()
                        .like("pos.pos_name", queryVo.getDevName()))
                .eq("device.is_delete", DeviceConstant.NOT_DELETE)
                .eq("prod.is_delete", DeviceConstant.NOT_DELETE)
                .between(queryVo.getReportDateStart() != null && queryVo.getReportDateEnd() != null, "device.report_date", queryVo.getReportDateStart(), queryVo.getReportDateEnd());
        //加入权限过滤
        permsService.addPermSelect(qw, domain, "device.id");
        List<DeviceExportDto> exportDevice = deviceMapper.getExportDevice(qw);
        int i = 1;
        for (DeviceExportDto exportDto : exportDevice) {
            //设置序号字段
            exportDto.setId(i++);
            List<JSONObject> properties = prodUtils.getModelProperties(tenantId, exportDto.getProdNo());
            // 设置监测因子
            String jcyz = properties.stream().filter(e -> e.getBooleanValue(MetaDataConstant.PROPERTY_SHOW_IN_CHART)).map(e -> e.getString(MetaDataConstant.MODEL_NAME)).collect(Collectors.joining(","));
            exportDto.setJcyzList(jcyz);
            //设置iccid
            exportDto.setDeviceIccid(getIccid(exportDto.getProdNo(), exportDto.getDevNo(), tenantId));
            //设置频率
            exportDto.setFrequency(getFrequency(exportDto.getProdNo(), exportDto.getDevNo(), tenantId));
            //设置最后上线时间
            exportDto.setLoginTime(getLoginTime(tenantId, exportDto.getDevNo()));
        }
        return exportDevice;
    }

    private String getDevPassword(String prodNo, String devNo, String tenantId) {
        Object password = redisTemplate.opsForValue().get(XiotDevConstant.getRedisDevicePropData(tenantId, prodNo, devNo + ":password"));
        //设置默认初始密码位123456，未上报就使用这个密码
        return password == null ? "123456" : password.toString().split(":")[0];
    }

    @Override
    public Integer getFrequency(String prodNo, String devNo, String tenantId) {
        Object frequency = redisTemplate.opsForValue().get(XiotDevConstant.getRedisDevicePropData(tenantId, prodNo, devNo + ":RtdInterval"));
        return frequency == null ? null : Integer.parseInt(frequency.toString().split(":")[0]) / 60;
    }

    @Override
    public String getIccid(String prodNo, String devNo, String tenantId) {
        Object iccid = redisTemplate.opsForValue().get(XiotDevConstant.getRedisDevicePropData(tenantId, prodNo, devNo + ":ICCID"));
        return iccid == null ? "" : iccid.toString().split(":")[0];
    }
    // 中山水务电子水池设备状态判断
    //电子水尺  y00000-Rtd 上报数据大于0时，心跳 35分钟 (2100s)来检测设备状态，数据等于小于0时，按照数据库规则判断
    @Override
    public String getY00000Rtd(String prodNo, String devNo, String tenantId) {
        Object y00000Rtd = redisTemplate.opsForValue().get(XiotDevConstant.getRedisDevicePropData(tenantId, prodNo, devNo + ":y00000-Rtd"));
        return  y00000Rtd == null ? "" : y00000Rtd.toString().split(":")[0];
    }
    @Override
    public List<XiotDevDeviceDto> findByNos(List<String> devNos) {
        List<XiotDevDeviceDto> dtos = this.baseMapper.findByNos(devNos);
        for (XiotDevDeviceDto dto : dtos) {
            dto.setPassword(getDevPassword(dto.getProdInfo().getProdNo(), dto.getDevNo(), BizContext.getTenantIdAsString()));
        }
        return dtos;
    }

    @Override
    public R<String> startFx() {
        String tenantId = BizContext.getTenantIdAsString();
        String startStatus = "已开启";
        //判断状态是否是已开启
        String s = redisTemplate.opsForValue().get(XiotDevConstant.getFxStatus(tenantId));
        if (s != null && s.equals(startStatus)) return new R<>(R.FAIL, "防汛已开启，请不要重复开启");
        //判断当前防汛指令是否全部完成，未完成不允许再次下发防汛指令
        Integer count = serviceLogMapper.selectCount(Wrappers.<XiotDevServiceLog>lambdaQuery()
                .eq(XiotDevServiceLog::getSrvType, DeviceConstant.SERVICE_SRV_TYPE_BY_FX)
                .eq(XiotDevServiceLog::getType, DeviceConstant.SERVICE_LOG_NOT_COMPLETE_TYPE));
        if (count > 0) {
            return new R<>(R.FAIL, "存在未完成的防汛指令，不可以开启防汛");
        }
        //1. 先获取当前的当前采集周期和防汛周期
        //2. 再批量修改
        QueryWrapper<DeviceServiceVo> qw = new QueryWrapper<>();
        qw.eq("device.is_startfx", true);
        List<DeviceServiceVo> voList = this.baseMapper.getFxDevice();
        for (DeviceServiceVo deviceDto : voList) {
            //查询配置消息
            ServiceCallMessage searchMsg = new ServiceCallMessage();
            searchMsg.setServiceId(ProdUtils.SNED_COMMAND_SERV_SIGN);
            searchMsg.setTenantId(tenantId);
            searchMsg.setProductNo(deviceDto.getProdNo());
            searchMsg.setDeviceNo(deviceDto.getDevNo());
            //修改配置消息
            ServiceCallMessage updateMsg = new ServiceCallMessage();
            BeanUtils.copyProperties(searchMsg, updateMsg);
            String password = getDevPassword(deviceDto.getProdNo(), deviceDto.getDevNo(), tenantId);
            //设置相应参数
            Map<String, Object> searchParam = new HashMap<>();
            searchMsg.setParams(searchParam);
            searchParam.put("PW", password);
            searchParam.put("CN", "1075");
            searchParam.put("INS", "READRtdInterval;READSendRtdInterval");
            searchParam.put("taskType", "保存配置");
            searchParam.put("devAccessMode",deviceDto.getDevAccessMode());

            Map<String, Object> updateParam = new HashMap<>();
            updateMsg.setParams(updateParam);
            updateParam.put("PW", password);
            updateParam.put("CN", "1074");
            updateParam.put("INS", "RtdInterval=60;SendRtdInterval=60");
            updateParam.put("taskType", "加密配置");
            updateParam.put("devAccessMode",deviceDto.getDevAccessMode());

            //构建返回的通知对象
            AbstractQueueRpcSupport.DevServiceNoticeObj<XiotDevSrvCallReplyDto> noticeObj = new AbstractQueueRpcSupport.DevServiceNoticeObj<>();
            noticeObj.setServiceType(AbstractQueueRpcSupport.DevServiceNoticeObj.ASYNC_SERVICE_CALL);
            if (deviceDto.getHeart() != null && deviceDto.getHeart() > 60) noticeObj.setTimeout(deviceDto.getHeart());
            srvRpc.doCall(searchMsg, noticeObj, msg -> {
                //消息发送之后注册回调
                ServiceLogUtil.sendSuccessRecord(msg, DeviceConstant.SERVICE_SRV_TYPE_BY_FX);
                //查询成功之后发送修改message
                noticeObj.setSuccessCall(e -> {
                    log.debug("收到设备{}的防汛查询响应，开始下发修改指令", deviceDto.getDevNo());
                    AbstractQueueRpcSupport.DevServiceNoticeObj<XiotDevSrvCallReplyDto> noticeObjUp = new AbstractQueueRpcSupport.DevServiceNoticeObj<>();
                    noticeObjUp.setServiceType(AbstractQueueRpcSupport.DevServiceNoticeObj.ASYNC_SERVICE_CALL);
                    if (deviceDto.getHeart() != null && deviceDto.getHeart() > 60)
                        noticeObj.setTimeout(deviceDto.getHeart());
                    srvRpc.doCall(updateMsg, noticeObjUp, upmsg -> ServiceLogUtil.sendSuccessRecord(upmsg, DeviceConstant.SERVICE_SRV_TYPE_BY_FX));
                });
            });
        }
        redisTemplate.opsForValue().set(XiotDevConstant.getFxStatus(tenantId), startStatus);
        return new R<>("防汛模式开启成功");
    }

    @Override
    public R<String> closeFx() {
        String tenantId = BizContext.getTenantIdAsString();
        String closeStatus = "已关闭";
        String s = redisTemplate.opsForValue().get(XiotDevConstant.getFxStatus(tenantId));
        if (s == null || s.equals(closeStatus)) return new R<>(R.FAIL, "防汛已关闭，请不要重复关闭");
        //判断当前防汛指令是否全部完成，未完成不允许再次下发防汛指令
        Integer count = serviceLogMapper.selectCount(Wrappers.<XiotDevServiceLog>lambdaQuery()
                .eq(XiotDevServiceLog::getSrvType, DeviceConstant.SERVICE_SRV_TYPE_BY_FX)
                .eq(XiotDevServiceLog::getType, DeviceConstant.SERVICE_LOG_NOT_COMPLETE_TYPE));
        if (count > 0) {
            return new R<>(R.FAIL, "存在未完成的防汛指令，不可以关闭防汛");
        }
        //1. 查找到上一次成功保存的配置
        List<FxServLogDto> dtos = serviceLogMapper.getBeforeFxConf();
        // 2. 下发修改配置指令
        for (FxServLogDto logDto : dtos) {
            ServiceCallMessage updateMsg = new ServiceCallMessage();
            updateMsg.setServiceId(ProdUtils.SNED_COMMAND_SERV_SIGN);
            updateMsg.setTenantId(tenantId);
            updateMsg.setProductNo(logDto.getProdNo());
            updateMsg.setDeviceNo(logDto.getDevNo());
            String password = getDevPassword(logDto.getProdNo(), logDto.getDevNo(), tenantId);
            Map<String, Object> updateParam = new HashMap<>();
            updateMsg.setParams(updateParam);
            updateParam.put("PW", password);
            updateParam.put("CN", "1074");
            updateParam.put("INS", String.format("RtdInterval=%d;SendRtdInterval=%d", logDto.getRtdInterval(), logDto.getSendRtdInterval()));
            updateParam.put("taskType", "还原配置");
            updateParam.put("devAccessMode",logDto.getDevAccessMode());

            //构建返回的通知对象
            AbstractQueueRpcSupport.DevServiceNoticeObj<XiotDevSrvCallReplyDto> noticeObj = new AbstractQueueRpcSupport.DevServiceNoticeObj<>();
            noticeObj.setServiceType(AbstractQueueRpcSupport.DevServiceNoticeObj.ASYNC_SERVICE_CALL);
            if (logDto.getHeart() != null && logDto.getHeart() > 60) noticeObj.setTimeout(logDto.getHeart());
            srvRpc.doCall(updateMsg, noticeObj, msg -> ServiceLogUtil.sendSuccessRecord(msg, DeviceConstant.SERVICE_SRV_TYPE_BY_FX));
        }
        redisTemplate.opsForValue().set(XiotDevConstant.getFxStatus(tenantId), closeStatus);
        return new R<>("防汛模式关闭成功");
    }

    @Override
    public void sendTimingCommand(String taskType, Consumer<Message> consumer) {
        List<TimeData> deviceDtoList = deviceMapper.getAllHJ212Device();
        for (TimeData deviceData : deviceDtoList) {
            String tenantId = deviceData.getTenantId() + "";
            ServiceCallMessage updateMsg = new ServiceCallMessage();
            updateMsg.setServiceId(ProdUtils.SNED_COMMAND_SERV_SIGN);
            updateMsg.setTenantId(tenantId);
            updateMsg.setProductNo(deviceData.getProdNo());
            updateMsg.setDeviceNo(deviceData.getDeviceNo());
            String password = getDevPassword(deviceData.getProdNo(), deviceData.getDeviceNo(), tenantId);
            Map<String, Object> updateParam = new HashMap<>();
            updateMsg.setParams(updateParam);
            updateParam.put("PW", password);
            updateParam.put("CN", "1074");
            updateParam.put("INS", String.format("SystemTime=" + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date())));
            updateParam.put("taskType", taskType);
            updateParam.put("devAccessMode",deviceData.getDevAccessMode());
            //构建返回的通知对象
            AbstractQueueRpcSupport.DevServiceNoticeObj<XiotDevSrvCallReplyDto> noticeObj = new AbstractQueueRpcSupport.DevServiceNoticeObj<>();
            noticeObj.setServiceType(AbstractQueueRpcSupport.DevServiceNoticeObj.ASYNC_SERVICE_CALL);
            Long heart = deviceData.getHeart();
            if (heart != null && heart > 60)
                noticeObj.setTimeout(heart);
            srvRpc.doCall(updateMsg, noticeObj, consumer);
        }
    }


    @Override
    public List<JSONObject> getHistoryDataForOneProd(DeviceHistoryShareResVo resVo) {
        List<XiotDevDeviceDto> dtos = deviceMapper.findByNos(resVo.getDevNos());
        Map<String, XiotDevDeviceDto> dtoMap = dtos.stream().collect(Collectors.toMap(XiotDevDeviceDto::getDevNo, e -> e));
        resVo.setDtoMap(dtoMap);
        resVo.setProdNo(dtos.get(0).getProdInfo().getProdNo());
        return storageEngine.getHistoryDataForDataShow(resVo);
    }

    /**
     * 验证设备编码和设备名称是否重复
     */
    private void validate(String devNo, String devName) {
        LambdaQueryWrapper<XiotDevDevice> ew = Wrappers.<XiotDevDevice>lambdaQuery()
                .eq(XiotDevDevice::getDevNo, devNo)
                .or()
                .eq(XiotDevDevice::getDevName, devName);
        int count = this.count(ew);
        Assert.isTrue(count == 0, "设备:"+devNo+"已被添加，存在编码或名称重复");
    }


    @Override
    public Page<XiotDevDeviceVo> getPage(Page<XiotDevDeviceDto> page, Wrapper<XiotDevDevice> qw) {
        page = this.baseMapper.getPage(page, qw);
        for (XiotDevDeviceDto record : page.getRecords()) {
            record.setLoginTime(getLoginTime(record.getTenantId(), record.getDevNo()));
            record.setPassword(getDevPassword(record.getProdInfo().getProdNo(), record.getDevNo(), BizContext.getTenantIdAsString()));
        }
        return PageUtils.init(page, XiotDevDeviceVo::new);
    }

    public LocalDateTime getLoginTime(String tenantId, String devNo) {
        String loginTime = redisTemplate.opsForValue().get(XiotDevConstant.getDeviceLastLoginTime(tenantId, devNo));
        return loginTime == null ? null : LocalDateTime.ofInstant(Instant.ofEpochMilli(Long.parseLong(loginTime)), ZoneId.systemDefault());
    }

    @Override
    public Page<XiotDevDeviceDto> pageDev(Page<XiotDevDeviceDto> page, Long prodId) {
        QueryWrapper<XiotDevDevice> qw = new QueryWrapper<>();
        if (BizContext.getRoleList().contains(XiotSystemConstant.TENANT_ROLE)) {
            qw.eq("device.prod_id", prodId).
                    eq("device.tenant_id", BizContext.getTenantId()).
                    eq("device.is_delete", DeviceConstant.NOT_DELETE);
            return getDevPage(page, qw);
        } else {
            qw.eq("p.user_id", BizContext.getUserId()).
                    eq("p.perm_type", XiotDevConstant.DEV_PERM_TYPE_DEVICE).
                    eq("device.is_delete", DeviceConstant.NOT_DELETE);
            return getDevPage2(page, qw);
        }


    }

    private Page<XiotDevDeviceDto> getDevPage2(Page<XiotDevDeviceDto> page, QueryWrapper<XiotDevDevice> qw) {
        return this.baseMapper.getDevPage2(page, qw);

    }

    private Page<XiotDevDeviceDto> getDevPage(Page<XiotDevDeviceDto> page, QueryWrapper<XiotDevDevice> qw) {
        return this.baseMapper.getDevPage(page, qw);
    }

    @Override
    public List<MapModelVo> getMapModelShow(List<String> devNos) {
        String tenantId = BizContext.getTenantIdAsString();
        Map<String, String> map = new HashMap<>();
        map.put("ywj", ZSConstant.SSYW_SIGN);
        map.put("llj", "w00001-Rtd");
        map.put("szy", "w01018-Rtd");
        map.put("nljcz", "y00000-Rtd");
        map.put("ylj", "y10000-Rtd");
        List<MapModelVo> res = new ArrayList<>();
        for (Map.Entry<String, String> entry : map.entrySet()) {
            List<XiotDevDeviceDto> deviceDtos = this.baseMapper.findByProdTypeNo(entry.getKey());
            Map<String, List<XiotDevDeviceDto>> collect = deviceDtos.stream().collect(Collectors.groupingBy(e -> e.getProdInfo().getProdNo()));
            String keyword = entry.getValue();
            List<MapModelVo> tempRes = new ArrayList<>();
            for (Map.Entry<String, List<XiotDevDeviceDto>> prodEntry : collect.entrySet()) {
                Set<String> keys = devNos.stream().map(e -> XiotDevConstant.getRedisDevicePropData(tenantId, prodEntry.getKey(), e + ":" + keyword)).collect(Collectors.toSet());
                JSONObject currentSign = prodUtils.getModelProperties(tenantId, prodEntry.getKey())
                        .stream().filter(e -> e.getString(MetaDataConstant.MODEL_METRIC).equals(keyword)).findAny().orElse(null);
                if (currentSign == null) {
                    log.debug("未识别到指定metadata:{}:{}物模型数据中的{} 属性 ", tenantId, prodEntry.getKey(), keyword);
                    continue;
                }
                for (String redisKey : keys) {
                    String[] split = redisKey.split(":");
                    String sign = split[3];
                    DevicePropVo devicePropVo = new DevicePropVo();
                    setProdVoByRedis(currentSign, redisKey, sign, devicePropVo);
                    if (devicePropVo.getSign() != null) {
                        MapModelVo mapModelVo = new MapModelVo();
                        mapModelVo.setDevNo(redisKey.split(":")[2]);
                        mapModelVo.setSign(devicePropVo.getSign());
                        mapModelVo.setName(devicePropVo.getName());
                        mapModelVo.setValue(devicePropVo.getValue());
                        tempRes.add(mapModelVo);
                    }
                }
            }
            if ("ywj".equals(entry.getKey())) {
                Map<String, XiotDevDeviceDto> dtoMap = deviceDtos.stream().collect(Collectors.toMap(XiotDevDeviceDto::getDevNo, e -> e));
                for (MapModelVo mapModelVo : tempRes) {
                    XiotDevDeviceDto deviceDto = dtoMap.get(mapModelVo.getDevNo());
                    if (deviceDto.getY0000h() != null) {
                        mapModelVo.setSign(ZSConstant.Y0000H);
                        mapModelVo.setName(ZSConstant.HJGC);
                        BigDecimal zjgc = new BigDecimal(mapModelVo.getValue().toString()).add(BigDecimal.valueOf(deviceDto.getY0000h()));
                        mapModelVo.setValue(zjgc.setScale(2, RoundingMode.HALF_UP));
                    }
                }
            }
            res.addAll(tempRes);
        }
        return res;
    }

    @Override
    public XiotDevDeviceVo findById(Long id) {
        String tenantId = BizContext.getTenantIdAsString();
        XiotDevDeviceDto dto = this.baseMapper.findById(id);
        if (dto == null) {
            return null;
        }
        dto.setLoginTime(getLoginTime(tenantId, dto.getDevNo()));
        XiotDevDeviceVo vo = new XiotDevDeviceVo();
        BeanUtils.copyProperties(dto, vo);
        vo.setDeviceIccid(getIccid(vo.getProdInfo().getProdNo(), vo.getDevNo(), tenantId));
        vo.setPassword(getDevPassword(vo.getProdInfo().getProdNo(), vo.getDevNo(), tenantId));
        vo.setFrequency(getFrequency(vo.getProdInfo().getProdNo(), vo.getDevNo(), tenantId));
        return vo;
    }

    @Override
    public List<DevicePropVo> getPropDataList(XiotDevicePropDto propDto) {
        if (StrUtil.isNotBlank(propDto.getKeyword())) {
            if (ZSConstant.Y0000Z.equals(propDto.getKeyword()) || ZSConstant.Y0000H.equals(propDto.getKeyword())) {
                propDto.setKeyword(ZSConstant.SSYW_SIGN);
            }
        }
        String tenantId = BizContext.getTenantIdAsString();
        List<JSONObject> modelProperties = prodUtils.getModelProperties(tenantId, propDto.getProdNo());
        String prefix = XiotDevConstant.getRedisDevicePropData(tenantId, propDto.getProdNo(), propDto.getDeviceNo()) + ":";
        //获取指定设备下所有的key **包括第二层级目录
        Set<String> keys = redisUtil.getMatchKeys(prefix + "**");
        Map<String, DevicePropVo> result = new HashMap<>();
        //属性 list转map加快查找
        Map<String, JSONObject> propMap = prodUtils.getModelPropMetricCache(modelProperties.stream()
                .filter(prop -> {
                    if (CharSequenceUtil.isNotBlank(propDto.getKeyword())) {
                        return prop.getString(MetaDataConstant.MODEL_METRIC).contains(propDto.getKeyword()) ||
                                prop.getString(MetaDataConstant.MODEL_NAME).contains(propDto.getKeyword());
                    }
                    return true;
                }));
        XiotDevDevice device = getOne(Wrappers.<XiotDevDevice>lambdaQuery().eq(XiotDevDevice::getDevNo, propDto.getDeviceNo()));
        //如果设备在线，直接用redis里面存储的实时数据
        if (DeviceConstant.ONLINE.equals(device.getStatus())) {
            for (String redisKey : keys) {
                String sign = redisKey.substring(redisKey.indexOf(prefix) + prefix.length());
                //如果是子属性，获取父metric
                if (sign.contains(":")) {
                    String parentMetric = sign.substring(0, sign.indexOf(":"));
                    if (propMap.containsKey(parentMetric)) {
                        String childMetric = sign.substring(sign.indexOf(":") + 1);
                        result.put(parentMetric, setProdVoByRedis(propMap.get(parentMetric), redisKey, childMetric, result.getOrDefault(parentMetric, new DevicePropVo())));
                    } else if (StrUtil.isBlank(propDto.getKeyword())) {
                        //指定keywaord查询属性，已经过滤了物模型不应该在提示未找到物模型
                        log.debug("未识别到指定metadata:{}:{}物模型数据中的{} 属性 ", tenantId, propDto.getProdNo(), parentMetric);
                    }

                } else {
                    if (propMap.containsKey(sign)) {
                        result.put(sign, setProdVoByRedis(propMap.get(sign), redisKey, sign, result.getOrDefault(sign, new DevicePropVo())));
                    } else if (StrUtil.isBlank(propDto.getKeyword())) {
                        log.debug("未识别到指定metadata:{}:{}物模型数据中的{} 属性 ", tenantId, propDto.getProdNo(), sign);

                    }
                }
            }
        }
        //不在线时获取设备影子的缓存当作上报的数据
        else if (DeviceConstant.OFFLINE.equals(device.getStatus())) {
            Object o = redisUtil.get(XiotDevConstant.getDeviceShadowData(tenantId, propDto.getDeviceNo()));
            if (o == null) return Collections.emptyList();
            JSONObject shadowObject = (JSONObject) o;
            JSONObject reported = shadowObject.getJSONObject("state").getJSONObject("reported");
            for (Map.Entry<String, Object> reportValue : reported.entrySet()) {
                String sign = reportValue.getKey();
                Object value = reportValue.getValue();
                //结构体属性
                if (value instanceof Map) {
                    Map<String, Object> parent = (Map<String, Object>) value;
                    parent.forEach((k, v) -> {
                        Long timestamp = shadowObject.getJSONObject("metadata").getJSONObject("reported").getJSONObject(sign).getJSONObject(k).getLong("timestamp");
                        result.put(sign, setProdVo(propMap.get(sign), k, v.toString(), result.getOrDefault(sign, new DevicePropVo()), timestamp));
                    });
                    //普通属性
                } else {
                    if (propMap.containsKey(sign)) {
                        Long timestamp = shadowObject.getJSONObject("metadata").getJSONObject("reported").getJSONObject(sign).getLong("timestamp");
                        result.put(sign, setProdVo(propMap.get(sign), sign, value.toString(), result.getOrDefault(sign, new DevicePropVo()), timestamp));
                    } else {
                        log.debug("未识别到指定metadata:{}:{}物模型数据中的{} 属性 ", tenantId, propDto.getProdNo(), sign);

                    }
                }
            }

        }
        List<String> signList = modelProperties.stream().map(e -> e.getString(MetaDataConstant.MODEL_METRIC)).collect(Collectors.toList());
        List<DevicePropVo> res = new ArrayList<>(result.values());
        res.sort(Comparator.comparingInt(o -> signList.indexOf(o.getSign())));
        if (res.size() > 0 && StrUtil.isNotBlank(propDto.getKeyword())) {
            if (ZSConstant.Y0000Z.equals(propDto.getKeyword())) {
                XiotDevDeviceDto dev = deviceMapper.findByNo(propDto.getDeviceNo());
                JSONObject currentSign = propMap.get(ZSConstant.Y0000Z);
                DevicePropVo devicePropVo = res.get(0);
                devicePropVo.setName(currentSign.getString(MetaDataConstant.MODEL_NAME));
                devicePropVo.setSign(ZSConstant.Y0000Z);
                devicePropVo.setValue(Float.parseFloat(devicePropVo.getValue().toString()) + dev.getY0000z());
                devicePropVo.setType(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE));
                devicePropVo.setUnit(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS).getString(MetaDataConstant.MODEL_UNIT));
            } else if (ZSConstant.Y0000H.equals(propDto.getKeyword())) {
                XiotDevDeviceDto dev = deviceMapper.findByNo(propDto.getDeviceNo());
                JSONObject currentSign = propMap.get(ZSConstant.Y0000H);
                DevicePropVo devicePropVo = res.get(0);
                devicePropVo.setName(currentSign.getString(MetaDataConstant.MODEL_NAME));
                devicePropVo.setSign(ZSConstant.Y0000H);
                devicePropVo.setValue(Float.parseFloat(devicePropVo.getValue().toString()) + dev.getY0000h());
                devicePropVo.setType(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE));
                devicePropVo.setUnit(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS).getString(MetaDataConstant.MODEL_UNIT));
            }
        }
        return res;
    }

    @Override
    public List<DevicePropVo> getPropDataList2(ZHDeviceShareVo propDto) {
        String tenantId = BizContext.getTenantIdAsString();
        List<DevicePropVo> res = new ArrayList<>();
        List<JSONObject> properties = prodUtils.getModelProperties(tenantId, propDto.getProdNo());
        List<String> metricSigns = properties.stream().map(prop -> XiotDevConstant.getRedisDevicePropData(tenantId, propDto.getProdNo(), propDto.getDevNo() + ":" + prop.getString(MetaDataConstant.MODEL_METRIC))).collect(Collectors.toList());
        List<String> valueList = redisTemplate.opsForValue().multiGet(metricSigns);
        if (valueList == null) return res;
        int frequency = Collections.frequency(valueList, null);
        if (frequency == metricSigns.size()) return res;
        Map<String, JSONObject> propMap = prodUtils.getModelPropMetricCache(properties.stream());
        for (int i = 0; i < properties.size(); i++) {
            String o = valueList.get(i);
            if (o == null) continue;
            JSONObject currentSign = properties.get(i);
            String sign = currentSign.getString(MetaDataConstant.MODEL_METRIC);
            DevicePropVo devicePropVo1 = new DevicePropVo();
            devicePropVo1.setName(currentSign.getString("name"));
            devicePropVo1.setType(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE));
            //数据库存储格式拆分 value:timestamp
            int lastIndexOf = o.lastIndexOf(":");
            String value = o.substring(0, lastIndexOf);
            Long timestamp = Long.parseLong(o.substring(lastIndexOf + 1));
            devicePropVo1 = setProdVo(currentSign, sign, value, devicePropVo1, timestamp);
            res.add(devicePropVo1);
            if (sign.equals(ZSConstant.SSYW_SIGN)) {
                if (propDto.getY0000z() != null) {
                    currentSign = propMap.get(ZSConstant.Y0000Z);
                    if (currentSign != null) {
                        DevicePropVo devicePropVo = new DevicePropVo();
                        devicePropVo.setName(currentSign.getString(MetaDataConstant.MODEL_NAME));
                        devicePropVo.setSign(ZSConstant.Y0000Z);
                        devicePropVo.setValue(BigDecimal.valueOf(Float.parseFloat(value) + propDto.getY0000z()).setScale(3, RoundingMode.HALF_UP));
                        devicePropVo.setType(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE));
                        devicePropVo.setUnit(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS).getString(MetaDataConstant.MODEL_UNIT));
                        devicePropVo.setTime(devicePropVo1.getTime());
                        res.add(devicePropVo);
                    } else log.warn("设备类型编码={}的物模型中珠基高程未正确定义", propDto.getProdNo());

                }
                if (propDto.getY0000z() != null) {
                    currentSign = propMap.get(ZSConstant.Y0000H);
                    if (currentSign != null) {
                        DevicePropVo devicePropVo = new DevicePropVo();
                        devicePropVo.setName(currentSign.getString(MetaDataConstant.MODEL_NAME));
                        devicePropVo.setSign(ZSConstant.Y0000H);
                        devicePropVo.setValue(BigDecimal.valueOf(Float.parseFloat(value) + propDto.getY0000h()).setScale(3, RoundingMode.HALF_UP));
                        devicePropVo.setType(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE));
                        devicePropVo.setUnit(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS).getString(MetaDataConstant.MODEL_UNIT));
                        devicePropVo.setTime(devicePropVo1.getTime());
                        res.add(devicePropVo);
                    } else log.warn("设备类型编码={}的物模型中黄基高程未正确定义", propDto.getProdNo());
                }
            }
        }
        return res;
    }

    @Override
    public Map<String, List<DevicePropVo>> getPropDataByProdNo(String prodNo) {
        String tenantId = BizContext.getTenantIdAsString();
        Map<String, List<DevicePropVo>> res = new HashMap<>();
        Map<String, JSONObject> properties = prodUtils.getModelPropMetricCache(prodUtils.getModelProperties(tenantId, prodNo).stream());
        Set<String> keys = redisUtil.getMatchKeys(XiotDevConstant.getRedisDevicePropData(tenantId, prodNo, "*"));
        List<String> valueList = redisTemplate.opsForValue().multiGet(keys);
        if (valueList == null) return res;
        int i = 0;
        for (String key : keys) {
            String o = valueList.get(i);
            i++;
            if (o == null) continue;
            String[] keySplit = key.split(":");
            String sign = keySplit[3];
            JSONObject currentSign = properties.get(sign);
            if (currentSign == null) {
                log.debug("未识别到指定metadata:{}:{}物模型数据中的{} 属性 ", tenantId, prodNo, sign);
                continue;
            }
            String deviceNo = keySplit[2];
            int lastIndexOf = o.lastIndexOf(":");
            String value = o.substring(0, lastIndexOf);
            Long timestamp = Long.parseLong(o.substring(lastIndexOf + 1));
            if (keySplit.length == 4) {
                //数据库存储格式拆分 value:timestamp
                DevicePropVo devicePropVo = setProdVo(currentSign, sign, value, null, timestamp);
                res.putIfAbsent(deviceNo, new ArrayList<>());
                res.get(deviceNo).add(devicePropVo);
            }
            //如果包含结构体
            else {
                String childMetric = keySplit[4];
                if (StrUtil.isBlank(value)) continue;
                JSONObject childSign = currentSign.getJSONObject(MetaDataConstant.MODEL_STRUCT).getJSONObject(childMetric);
                if (childSign == null) {
                    log.debug("未识别到指定metadata:{}:{}物模型结构体{}数据中的{} 属性 ", tenantId, prodNo, sign, childSign);
                    continue;
                }
                res.putIfAbsent(deviceNo, new ArrayList<>());
                DevicePropVo devicePropVo = null;
                boolean ifContains = false;
                for (DevicePropVo propVo : res.get(deviceNo)) {
                    if (propVo.getSign().equals(sign)) {
                        devicePropVo = propVo;
                        ifContains = true;
                        break;
                    }
                }
                devicePropVo = setProdVo(currentSign, childMetric, value, devicePropVo, timestamp);
                if (!ifContains) {
                    res.get(deviceNo).add(devicePropVo);
                }
            }
        }
        return res;
    }

    @Override
    public Map<String, List<DevicePropVo>> getAllPropDataList(List<String> devNos) {
        Map<String, List<DevicePropVo>> map = new HashMap<>();
        //获取指定设备的实时数据
        for (XiotDevDeviceDto deviceDto : deviceMapper.findByNos(devNos)) {
            XiotDevicePropDto xiotDevicePropDto = new XiotDevicePropDto();
            xiotDevicePropDto.setDeviceNo(deviceDto.getDevNo());
            xiotDevicePropDto.setProdNo(deviceDto.getProdInfo().getProdNo());
            List<DevicePropVo> propDataList = getPropDataList(xiotDevicePropDto);
            map.put(deviceDto.getDevNo(), propDataList);
        }
        return map;
    }

    @Override
    public DevicePropVo getProdDataBySign(XiotDevicePropDto propDto) {
        String tenantId = BizContext.getTenantIdAsString();
        List<JSONObject> modelProperties = prodUtils.getModelProperties(tenantId, propDto.getProdNo());
        Optional<JSONObject> currentSignOptional = modelProperties.stream()
                .filter(prop -> prop.getString(MetaDataConstant.MODEL_METRIC).equals(propDto.getSign()))
                .findAny();
        if (!currentSignOptional.isPresent()) {
            log.warn("未找到该设备指定sign=" + propDto.getSign() + "的属性");
            return new DevicePropVo();
        }
        JSONObject currentSign = currentSignOptional.get();
        String type = currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE);
        //如果是结构体类型
        if (MetaDataConstant.METADATA_DATATYPE_STRUCT.equals(type) && CollectionUtils.isNotEmpty(currentSign.getJSONArray(MetaDataConstant.MODEL_STRUCT))) {
            List<JSONObject> structList = currentSign.getJSONArray(MetaDataConstant.MODEL_STRUCT).toJavaList(JSONObject.class);
            Map<String, JSONObject> structMap = structList.stream().collect(Collectors.toMap(struct -> struct.getString(MetaDataConstant.MODEL_METRIC), struct -> struct));
            currentSign.put(MetaDataConstant.MODEL_STRUCT, structMap);
            String prefix = XiotDevConstant.getRedisDevicePropData(tenantId, propDto.getProdNo(), propDto.getDeviceNo()) + ":" + propDto.getSign() + ":";
            Set<String> keys = redisUtil.getMatchKeys(prefix + "*");
            DevicePropVo propVo = new DevicePropVo();
            for (String redisKey : keys) {
                String sign = redisKey.substring(redisKey.indexOf(prefix) + prefix.length());
                setProdVoByRedis(currentSign, redisKey, sign, propVo);
            }
            return propVo;
        }
        String redisKey = XiotDevConstant.getRedisDevicePropData(tenantId, propDto.getProdNo(), propDto.getDeviceNo()) + ":" + propDto.getSign();
        return setProdVoByRedis(currentSign, redisKey, propDto.getSign(), new DevicePropVo());
    }

    private DevicePropVo setProdVoByRedis(JSONObject currentSign, String redisKey, String sign, DevicePropVo propVo) {
        String o = redisTemplate.opsForValue().get(redisKey);
        if (o == null) {
            log.debug("缓存中未获取到指定属性={}的实时数据，请检查", redisKey);
            DevicePropVo devicePropVo = new DevicePropVo();
            devicePropVo.setName(currentSign.getString("name"));
            devicePropVo.setSign(sign);
            devicePropVo.setType(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE));
            return devicePropVo;
        }
        //数据库存储格式拆分 value:timestamp
        int lastIndexOf = o.lastIndexOf(":");
        String value = o.substring(0, lastIndexOf);
        Long timestamp = Long.parseLong(o.substring(lastIndexOf + 1));
        return setProdVo(currentSign, sign, value, propVo, timestamp);


    }

    @Resource
    private XiotPictureAttaMapper picMapper;

    //设置设备实时数据属性值
    private DevicePropVo setProdVo(JSONObject currentSign, String sign, String value, DevicePropVo propVo, Long timestamp) {
        if (propVo == null) {
            propVo = new DevicePropVo();
        }
        JSONObject dataType = currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE);
        DateTime dateTime = new DateTime(timestamp);
        Instant instant = dateTime.toInstant();
        propVo.setName(currentSign.getString(MetaDataConstant.MODEL_NAME));
        propVo.setSign(currentSign.getString(MetaDataConstant.MODEL_METRIC));
        propVo.setTime(LocalDateTime.ofInstant(instant, ZoneId.systemDefault()));
        String type = dataType.getString(MetaDataConstant.MODEL_TYPE);
        propVo.setType(type);
        switch (type) {
            case MetaDataConstant.METADATA_DATATYPE_INT:
            case MetaDataConstant.METADATA_DATATYPE_FLOAT:
                propVo.setValue(value);
                propVo.setUnit(dataType.getJSONObject(MetaDataConstant.MODEL_SPECS).getString(MetaDataConstant.MODEL_UNIT));
                break;
            case MetaDataConstant.METADATA_DATATYPE_BOOL:
            case MetaDataConstant.METADATA_DATATYPE_ENUM:
                propVo.setValue(dataType.getJSONObject(MetaDataConstant.MODEL_SPECS).getString(value));
                break;
            case MetaDataConstant.METADATA_DATATYPE_STRUCT:
                DevicePropVo childPropVo = setProdVo(currentSign.getJSONObject(MetaDataConstant.MODEL_STRUCT).getJSONObject(sign), sign, value, new DevicePropVo(), timestamp);
                propVo.setSign(currentSign.getString(MetaDataConstant.MODEL_METRIC));
                propVo.getStruts().add(childPropVo);
                break;
            case MetaDataConstant.METADATA_DATATYPE_TEXT:
            case MetaDataConstant.METADATA_DATATYPE_TIME:
                propVo.setValue(value);
                break;
            case MetaDataConstant.METADATA_DATATYPE_IMAGE:
                //目前的数据是存在mysql中，这里也直接从mysql中取回去，之后考虑从图片服务器中获取
                Long picId = Long.parseLong(value);
                XiotPictureAtta xiotPictureAtta = picMapper.selectById(picId);
                propVo.setValue(xiotPictureAtta.getPicData());
                break;
            default:
                log.warn("未知的数据类型：type={}", type);
                break;
        }

        return propVo;
    }

    @Override
    public JSONObject getShadow(String tenantId, String prodNo, String devNo) {
        Object o = redisUtil.get(XiotDevConstant.getDeviceShadowData(tenantId, devNo));

        return o == null ? JSON.parseObject(SHADOW_INIT) : (JSONObject) o;
    }

    @Override
    public void setShadow(XiotDevicePropDto propDto) {
        String tenantId = BizContext.getTenantIdAsString();
        Assert.notNull(propDto.getDesired(), "期望属性值不能为空");
        XiotDevDeviceDto device = deviceMapper.findByNo(propDto.getDeviceNo());
        JSONObject shadowObject = getShadow(tenantId, propDto.getProdNo(), propDto.getDeviceNo());
        long currentTimeMillis = System.currentTimeMillis();
        List<JSONObject> modelProperties = prodUtils.getModelProperties(tenantId, propDto.getProdNo());
        try {
            for (Map.Entry<String, Object> entry : propDto.getDesired().entrySet()) {
                if (StrUtil.isNotBlank(entry.getValue().toString())) {
                    boolean ifContains = false;
                    //设备在线时直接下发修改属性命令
                    if (DeviceConstant.ONLINE.equals(device.getStatus())) {
                        propDto.setSign(entry.getKey());
                        propDto.setValue(entry.getValue());
                        controlDevice(propDto);
                    }
                    //不在线时缓存修改执行，等到设备再上线时下发指令
                    else if (DeviceConstant.OFFLINE.equals(device.getStatus())) {
                        for (JSONObject prop : modelProperties) {
                            if (prop.getString(MetaDataConstant.MODEL_METRIC).equals(entry.getKey())) {
                                ifContains = true;
                                Object result = checkValue(prop, entry.getValue(), MetaDataConstant.METADATA_TYPE_PROPERTY);
                                shadowObject.getJSONObject("state").getJSONObject("desired").put(entry.getKey(), result);
                                break;
                            }
                        }

                    }
                    if (ifContains)
                        throw new IllegalArgumentException(CharSequenceUtil.format("修改设备影子失败：物模型中未识别到sign={}的属性", entry.getKey()));
                    JSONObject timestampValue = new JSONObject();
                    timestampValue.put("timestamp", currentTimeMillis);
                    //结构体数据处理
                    if (entry.getValue() instanceof HashMap) {
                        JSONObject parentObject = new JSONObject();
                        shadowObject.getJSONObject("metadata").getJSONObject("desired").put(entry.getKey(), parentObject);
                        ((HashMap<String, Object>) entry.getValue()).keySet().forEach(k -> parentObject.put(k, timestampValue));
                    }
                    //非结构体设备影子数据处理
                    else {
                        shadowObject.getJSONObject("metadata").getJSONObject("desired").put(entry.getKey(), timestampValue);
                    }
                }
            }
        } catch (JSONException e) {
            log.error(e.toString());
            
            throw new BusinessException(DevErrorCodeEnum.JSON_PARSE_ERROR);
        }
        shadowObject.put("timestamp", currentTimeMillis);
        String key = XiotDevConstant.getDeviceShadowData(tenantId, propDto.getDeviceNo());
        redisUtil.set(key, shadowObject);
    }


    @Override
    public void sendShadowCommand(String tenantId, String prodNo, String devNo) {
        JSONObject shadowObject = getShadow(tenantId, prodNo, devNo);
        JSONObject desired = shadowObject.getJSONObject("state").getJSONObject("desired");
        for (Map.Entry<String, Object> entry : desired.entrySet()) {
            XiotDevicePropDto xiotDevProdDto = new XiotDevicePropDto();
            xiotDevProdDto.setDeviceNo(devNo);
            xiotDevProdDto.setProdNo(prodNo);
            xiotDevProdDto.setSign(entry.getKey());
            xiotDevProdDto.setValue(entry.getValue());
            //发送修改属性请求
            controlDevice(xiotDevProdDto);
        }
        //清空desired属性
        shadowObject.getJSONObject("state").put("desired", new JSONObject());
        String key = XiotDevConstant.getDeviceShadowData(BizContext.getTenantIdAsString(), devNo);
        redisUtil.set(key, shadowObject);
    }

    @Override
    public DeferredResult callServiceBySign(XiotDeviceCallServiceDto serviceDto) {
        XiotDevDeviceDto deviceDto = deviceMapper.findByNo(serviceDto.getDevNo());
        String tenantId = BizContext.getTenantIdAsString();
        List<JSONObject> modelService = prodUtils.getModelService(tenantId, deviceDto.getProdInfo().getProdNo());
        //同步返回 deferredResult
        DeferredResult<R<XiotDevSrvCallReplyDto>> deferredResult = getTimeOutDeferredResult();
        //异步返回 stringResult
        DeferredResult<R<String>> stringResult = getTimeOutStringResult();
        for (JSONObject service : modelService) {
            if (service.getString(MetaDataConstant.MODEL_METRIC).equals(serviceDto.getServiceSign())) {
                //构建发送的消息
                ServiceCallMessage callMessage = getServiceCallMessage(serviceDto, tenantId, deviceDto.getProdInfo().getProdNo());
                //set设备入网方式
                callMessage.getParams().put("devAccessMode",deviceDto.getDevAccessMode());

                //构建返回的通知对象
                AbstractQueueRpcSupport.DevServiceNoticeObj<XiotDevSrvCallReplyDto> noticeObj = new AbstractQueueRpcSupport.DevServiceNoticeObj<>();
                noticeObj.setDeferredResult(deferredResult);
                noticeObj.setStringResult(stringResult);
                noticeObj.setCallBackUrl(serviceDto.getCallBackUrl());
                noticeObj.setUserId(BizContext.getUserId() + "");
                String serviceType = service.getString(MetaDataConstant.SERVICE_CALL_TYPE);
                if (MetaDataConstant.SYNC_CALL.equals(serviceType)) {
                    noticeObj.setServiceType(AbstractQueueRpcSupport.DevServiceNoticeObj.SYNC_SERVICE_CALL);
                    srvRpc.doCall(callMessage, noticeObj, msg -> ServiceLogUtil.sendSuccessRecord(msg, DeviceConstant.SERVICE_SRV_TYPE_BY_USER));
                    return deferredResult;
                } else if (MetaDataConstant.ASYNC_CALL.equals(serviceType)) {
                    noticeObj.setServiceType(AbstractQueueRpcSupport.DevServiceNoticeObj.ASYNC_SERVICE_CALL);
                    if (deviceDto.getHeart() != null && deviceDto.getHeart() > 60)
                        noticeObj.setTimeout(deviceDto.getHeart());
                    srvRpc.doCall(callMessage, noticeObj, msg -> ServiceLogUtil.sendSuccessRecord(msg, DeviceConstant.SERVICE_SRV_TYPE_BY_USER));
                    return stringResult;
                }
            }
        }
        deferredResult.setErrorResult(new R<>(R.FAIL, "未找到指定的服务，请检查", null));
        return deferredResult;
    }

    @Override
    public CompletableFuture<XiotDevSrvCallReplyDto> callServiceBySignRpc(XiotDeviceCallServiceDto serviceDto) {
        XiotDevDeviceDto deviceDto = deviceMapper.findByNo(serviceDto.getDevNo());
        if (DeviceConstant.OFFLINE.equals(deviceDto.getStatus()))
            throw new IllegalStateException("服务调用失败：设备不在线无法下发服务调用指令");
        String tenantId = BizContext.getTenantIdAsString();
        List<JSONObject> modelService = prodUtils.getModelService(tenantId, deviceDto.getProdInfo().getProdNo());
        for (JSONObject service : modelService) {
            if (service.getString(MetaDataConstant.MODEL_METRIC).equals(serviceDto.getServiceSign())) {
                //构建发送的消息
                ServiceCallMessage callMessage = getServiceCallMessage(serviceDto, tenantId, deviceDto.getProdInfo().getProdNo());
                //构建返回的通知对象
                AbstractQueueRpcSupport.DevServiceNoticeObj<XiotDevSrvCallReplyDto> noticeObj = new AbstractQueueRpcSupport.DevServiceNoticeObj<>();
                noticeObj.setDeferredResult(new DeferredResult<>());
                noticeObj.setStringResult(new DeferredResult<>());
                noticeObj.setCallBackUrl(serviceDto.getCallBackUrl());
                noticeObj.setUserId(BizContext.getUserId() + "");
                String serviceType = service.getString(MetaDataConstant.SERVICE_CALL_TYPE);
                if (MetaDataConstant.SYNC_CALL.equals(serviceType)) {
                    noticeObj.setServiceType(AbstractQueueRpcSupport.DevServiceNoticeObj.SYNC_SERVICE_CALL);
                } else if (MetaDataConstant.ASYNC_CALL.equals(serviceType)) {
                    noticeObj.setServiceType(AbstractQueueRpcSupport.DevServiceNoticeObj.ASYNC_SERVICE_CALL);
                    if (deviceDto.getHeart() != null && deviceDto.getHeart() > 60)
                        noticeObj.setTimeout(deviceDto.getHeart());
                }
                return srvRpc.doCall(callMessage, noticeObj, msg -> ServiceLogUtil.sendSuccessRecord(msg, DeviceConstant.SERVICE_SRV_TYPE_BY_USER));
            }
        }
        CompletableFuture<XiotDevSrvCallReplyDto> result = new CompletableFuture<>();
        result.completeExceptionally(new IllegalStateException(CharSequenceUtil.format("未找到指定sign={}的服务，请检查", serviceDto.getServiceSign())));
        return result;
    }


    /**
     * 设备属性反控：构建通知对象
     */
    private CompletableFuture<XiotDevPropSetReplyDto> getNoticeObj(DeferredResult<R<XiotDevPropSetReplyDto>> deferredResult, PropertySetMessage setMessage) {
        AbstractQueueRpcSupport.DevServiceNoticeObj<XiotDevPropSetReplyDto> noticeObj = new AbstractQueueRpcSupport.DevServiceNoticeObj<>();
        noticeObj.setDeferredResult(deferredResult);
        noticeObj.setUserId(BizContext.getUserId() + "");
        noticeObj.setServiceType(AbstractQueueRpcSupport.DevServiceNoticeObj.SYNC_SERVICE_CALL);
        return propRpc.doCall(setMessage, noticeObj, null);
    }

    private <T> DeferredResult<R<T>> getTimeOutDeferredResult() {
        return new DeferredResult<>(30 * 1000L, new R<>(R.FAIL, "默认调用超时", null));
    }

    private DeferredResult<R<String>> getTimeOutStringResult() {
        return new DeferredResult<>(30 * 1000L, new R<>(R.FAIL, "默认调用超时", null));
    }


    private ServiceCallMessage getServiceCallMessage(XiotDeviceCallServiceDto serviceDto, String tenantId, String prodNo) {
        ServiceCallMessage callMessage = new ServiceCallMessage();
        callMessage.setServiceId(serviceDto.getServiceSign());
        Map<String, Object> param = serviceDto.getParam();
        List<JSONObject> modelService = prodUtils.getModelService(tenantId, prodNo);
        for (JSONObject service : modelService) {
            if (service.getString(MetaDataConstant.MODEL_METRIC).equals(serviceDto.getServiceSign())) {
                for (Map.Entry<String, Object> entry : param.entrySet()) {
                    List<JSONObject> inputDatas = service.getJSONArray(MetaDataConstant.MODEL_INPUT_DATA).toJavaList(JSONObject.class);
                    Map<String, JSONObject> inputMap = prodUtils.getModelServiceMetricCache(inputDatas.stream());
                    if (inputMap.containsKey(entry.getKey())) {
                        param.put(entry.getKey(), checkValue(inputMap.get(entry.getKey()), entry.getValue(), MetaDataConstant.METADATA_TYPE_SERVICE));
                    } else {
                        throw new IllegalArgumentException("服务调用失败：包含不存在的输入参数 " + entry.getKey() + "，请检查");
                    }
                    break; // NOSONAR
                }
            }
        }
        callMessage.setParams(serviceDto.getParam());
        callMessage.setTenantId(tenantId);
        callMessage.setProductNo(prodNo);
        callMessage.setDeviceNo(serviceDto.getDevNo());
        return callMessage;
    }


    @Override
    public Page<DeviceEventVo> getEventData(Page<DeviceEventVo> page, DeviceEventDto eventDto) {
        return policyUtil.getStoragePolicy(BizContext.getTenantIdAsString(), eventDto.getProdNo()).getDeviceEventVoPage(page, eventDto);
    }


    @Override
    public DeferredResult<R<XiotDevPropSetReplyDto>> controlDevice(XiotDevicePropDto dto) {
        XiotDevDeviceDto deviceDto = deviceMapper.findByNo(dto.getDeviceNo());
        if (DeviceConstant.OFFLINE.equals(deviceDto.getStatus()))
            throw new IllegalStateException("属性修改失败：设备不在线无法下发修改指令");
        String tenantId = BizContext.getTenantIdAsString();
        DeferredResult<R<XiotDevPropSetReplyDto>> deferredResult = getTimeOutDeferredResult();
        List<JSONObject> modelProperties = prodUtils.getModelProperties(tenantId, dto.getProdNo());
        for (JSONObject prop : modelProperties) {
            if (prop.getString(MetaDataConstant.MODEL_METRIC).equals(dto.getSign())) {
                //构建发送消息
                PropertySetMessage setMessage = getPropertySetMessage(prop, dto);
                getNoticeObj(deferredResult, setMessage);
                return deferredResult;
            }
        }
        deferredResult.setErrorResult(new R<>(R.FAIL, CharSequenceUtil.format("物模型中未识别到sign={}的属性", dto.getSign()), null));
        return deferredResult;
    }


    @Override
    public CompletableFuture<XiotDevPropSetReplyDto> controlDeviceRpc(XiotDevicePropDto dto) {
        XiotDevDeviceDto deviceDto = deviceMapper.findByNo(dto.getDeviceNo());
        if (DeviceConstant.OFFLINE.equals(deviceDto.getStatus()))
            throw new IllegalStateException("属性修改失败：设备不在线无法下发修改指令");
        String tenantId = BizContext.getTenantIdAsString();
        List<JSONObject> modelProperties = prodUtils.getModelProperties(tenantId, dto.getProdNo());
        //构建回调通知
        for (JSONObject prop : modelProperties) {
            if (prop.getString(MetaDataConstant.MODEL_METRIC).equals(dto.getSign())) {
                //构建发送消息
                PropertySetMessage setMessage = getPropertySetMessage(prop, dto);
                return getNoticeObj(new DeferredResult<>(), setMessage);
            }
        }
        CompletableFuture<XiotDevPropSetReplyDto> result = new CompletableFuture<>();
        result.completeExceptionally(new IllegalStateException(CharSequenceUtil.format("物模型中未识别到sign={}的属性", dto.getSign())));
        return result;
    }

    /**
     * 设备属性反控：构建要发送到kafka的消息
     */
    private PropertySetMessage getPropertySetMessage(JSONObject prop, XiotDevicePropDto dto) {
        Assert.notNull(prop.getString(MetaDataConstant.PROPERTY_ACCESS_MODE), () -> {
            log.error("未识别到物模型中的读写控制字段，请检查数据库");
            return "系统错误";
        });
        //校验读写字段
        Assert.isTrue(prop.getString(MetaDataConstant.PROPERTY_ACCESS_MODE).contains("w"), "设备属性 " + dto.getSign() + " 不允许修改");
        Object value = checkValue(prop, dto.getValue(), MetaDataConstant.METADATA_TYPE_PROPERTY);
        PropertySetMessage setMessage = new PropertySetMessage();
        Map<String, Object> properties = new HashMap<>();
        properties.put(dto.getSign(), value);
        setMessage.setProperties(properties);
        setMessage.setTenantId(BizContext.getTenantIdAsString());
        setMessage.setProductNo(dto.getProdNo());
        setMessage.setDeviceNo(dto.getDeviceNo());
        return setMessage;
    }

    private Object checkValue(JSONObject prop, Object value, String checkType) {
        Object result = value;
        String type;
        JSONObject specs;
        //服务的数据定义方式与事件和属性不同，这里单独处理
        if (MetaDataConstant.METADATA_TYPE_SERVICE.equals(checkType)) {
            type = prop.getString(MetaDataConstant.MODEL_TYPE);
            specs = prop.getJSONObject(MetaDataConstant.MODEL_SPECS);
        } else if (MetaDataConstant.METADATA_TYPE_PROPERTY.equals(checkType)) {
            type = prop.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE);
            specs = prop.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS);
        } else {
            log.error("checkType类型定义错误，请检查");
            throw new IllegalArgumentException("系统内部错误：参数传递错误");
        }
        switch (type) {
            case MetaDataConstant.METADATA_DATATYPE_BOOL:
                //bool类型，值必须是0/1
                Assert.isTrue("0".equals(value.toString()) || "1".equals(value.toString()), "bool类型属性校验失败：值必须为0/1");
                break;
            case MetaDataConstant.METADATA_DATATYPE_ENUM:
                //enum类型，值必须属于定义了的枚举值
                Assert.notNull(specs, "枚举类型属性校验失败：物模型未定义枚举字段");
                Assert.isTrue(specs.containsKey(value.toString()), "枚举类型属性校验失败：值必须属于枚举类型");
                break;
            case MetaDataConstant.METADATA_DATATYPE_INT: {
                //校验最大最小和步长
                int min = specs.getIntValue(MetaDataConstant.MODEL_INT_MIN);
                int max = specs.getIntValue(MetaDataConstant.MODEL_INT_MAX);
                int step = specs.getIntValue(MetaDataConstant.MODEL_INT_STEP);
                int parseValue = Integer.parseInt(value.toString());
                Assert.isTrue(parseValue >= min && parseValue <= max, "整数类型属性校验失败：值超出范围");
                if (step != 1) {
                    Assert.isTrue(parseValue % step == min, "整数类型属性校验失败：值不符合要求步长");
                }
                break;
            }
            case MetaDataConstant.METADATA_DATATYPE_FLOAT: {
                //校验最大最小，步长校验不准确，暂不校验
                double min = specs.getDouble(MetaDataConstant.MODEL_INT_MIN);
                double max = specs.getDouble(MetaDataConstant.MODEL_INT_MAX);
                double parseValue = Double.parseDouble(value.toString());
                Assert.isTrue(parseValue >= min && parseValue <= max, "浮点类型属性校验失败：值超出范围");
                break;
            }
            case MetaDataConstant.METADATA_DATATYPE_TEXT:
                //校验长度是否符合，不符合舍弃超出长度得部分
                int length = specs.getInteger(MetaDataConstant.MODEL_TEXT_LENGTH);
                if (value.toString().length() > length) {
                    result = value.toString().substring(0, length);
                }
                break;
            case MetaDataConstant.METADATA_DATATYPE_TIME: {
                //时间检验毫秒时间戳，都为数字且大于0
                Pattern pattern = Pattern.compile(NUMBER_PATTERN);
                Matcher matcher = pattern.matcher(value.toString());
                Assert.isTrue(matcher.matches(), "时间类型属性校验失败：时间戳出现非数字字符");
                long timestamp = Long.parseLong(value.toString());
                Assert.isTrue(timestamp >= 0, "时间类型属性校验失败：时间戳小于0");
                break;
            }
            case MetaDataConstant.METADATA_DATATYPE_STRUCT: {
                Assert.isTrue(value instanceof HashMap, "结构体类型属性校验失败：结构体类型数据传入不正确");
                HashMap<String, Object> structValue = (HashMap<String, Object>) value;
                List<JSONObject> structList = prop.getJSONArray(MetaDataConstant.MODEL_STRUCT).toJavaList(JSONObject.class);
                Map<String, JSONObject> structMap = structList.stream().collect(Collectors.toMap(struct -> struct.getString(MetaDataConstant.MODEL_METRIC), struct -> struct));
                for (Map.Entry<String, Object> entry : structValue.entrySet()) {
                    Assert.isTrue(structMap.containsKey(entry.getKey()), "结构体类型属性校验失败：包含不存在的子属性无法修改");
                    structValue.put(entry.getKey(), checkValue(structMap.get(entry.getKey()), entry.getValue(), checkType));
                }
                break;
            }
            default:
                throw new IllegalStateException("物模型属性值校验异常：未识别的属性类型type=" + type);
        }
        return result;
    }


}
