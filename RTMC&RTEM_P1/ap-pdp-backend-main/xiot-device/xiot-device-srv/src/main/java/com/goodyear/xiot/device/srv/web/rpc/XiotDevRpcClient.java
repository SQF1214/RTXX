package com.goodyear.xiot.device.srv.web.rpc;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.device.api.model.dto.*;
import com.goodyear.xiot.device.api.model.dto.es.SkuAvgEnergyTableVo;
import com.goodyear.xiot.device.api.model.vo.*;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.*;
import com.goodyear.xiot.device.srv.mapper.ExtruderStatusMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.service.*;
import com.goodyear.xiot.device.srv.util.IHisDataStoragePolicyUtil;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.vo.*;
import com.goodyear.xiot.device.api.service.IDevRcpApi;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.emq.entity.MqttUser;
import com.goodyear.xiot.device.srv.emq.service.MqttUserService;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevProdModel;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.service.*;
import com.goodyear.xiot.device.srv.util.IHisDataStoragePolicyUtil;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import com.goodyear.xiot.system.api.model.dto.XiotSystemTenantDto;
import io.swagger.annotations.Api;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @className: XiotDevRpcClient
 * @package: com.goodyear.xiot.device.srv.web.rpc
 * @author: fred
 * @date: 2021/12/22 15:56
 */
@RestController
@Api(tags = "rpc远程调用控制器")
public class XiotDevRpcClient implements IDevRcpApi {
    @Resource
    private XiotDevProdTypeService xiotDevProdTypeService;
    @Resource
    private XiotDevPermsService xiotDevPermsService;
    @Resource
    private XiotDevProdModelService xiotDevProdModelService;
    @Resource
    private XiotDevProdService prodService;
    @Resource
    private XiotDevPermsService permsService;
    @Resource
    private XiotDevProdModelService prodModelService;
    @Resource
    private XiotDevProdService xiotDevProdService;
    @Resource
    private XiotDevDeviceMapper xiotDevDeviceMapper;
    @Resource
    private XiotDevDeviceService deviceService;
    @Resource
    private MqttUserService mqttUserService;
    @Resource
    private IHisDataStoragePolicyUtil policyUtil;
    @Resource
    private SkuAvgEnergyTableService skuAvgEnergyTableService;
    @Resource
    private ProdUtils prodUtils;
    @Resource
    private ExtruderStatusMapper extruderStatusMapper;
    @Autowired //NOSONAR
    private FaultSnapshotService faultSnapshotService;
    @Autowired //NOSONAR
    private FaultSnapshotDetailService faultSnapshotDetailService;
    @Autowired //NOSONAR
    private EquipmentConfigurationService equipmentConfigurationService;
    @Override
    public R<XiotDevProdModuleDataVo> getModelDetail(XiotAdminDeviceModelDataDto dto) throws IOException {
        XiotDevProdModuleDataVo dataVo = new XiotDevProdModuleDataVo();
        //获取最新值从redis里面取
        if ("1".equals(dto.getType())) {
            XiotDevicePropDto propDto = new XiotDevicePropDto();
            propDto.setDeviceNo(dto.getDevNo());
            propDto.setProdNo(dto.getProdNo());
            propDto.setSign(dto.getMetric());
            DevicePropVo propVo = deviceService.getProdDataBySign(propDto);
            dataVo.setMetric(propVo.getSign());
            if (propVo.getTime() != null) {
                dataVo.setTimestamp(propVo.getTime().toEpochSecond(ZoneOffset.UTC));
            }
            dataVo.setValue(propVo.getValue());
        } else {
            dataVo = policyUtil.getStoragePolicy(BizContext.getTenantIdAsString(), dto.getProdNo()).getModelDetail(dto);
        }
        return new R<>(dataVo);
    }

    @Override
    public R<List<XiotDevProdVo>> getByProdTypeId(Long prodTypeId) {
        UserDomain domain = getUserDomain();
        List<XiotDevProdVo> result = null;
        List<Long> permIdList = permsService.getPermList(XiotDevConstant.DEV_PERM_TYPE_DEVICE, domain);
        if (permIdList.isEmpty()) {
            return new R<>(Collections.emptyList());
        }
        QueryWrapper<XiotDevDevice> qw = Wrappers.<XiotDevDevice>query()
                .in("device.id", permIdList)
                .eq("device.is_delete", DeviceConstant.NOT_DELETE);
        result = prodService.getHaveDeviceProd(qw, prodTypeId);
        return new R<>(result);
    }

    @Override
    public R<XiotDevDeviceDto> getDevById(Long devId) {

        XiotDevDeviceDto byId = xiotDevDeviceMapper.findById(devId);

        R r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(byId);
        return r;
    }

    @Override
    public R<XiotDevDeviceDto> getDevByIds(ArrayList<Long> devIds) {
        List<XiotDevDeviceDto> data = new ArrayList<>();
        for (Long devId : devIds) {

            data.add(xiotDevDeviceMapper.findById(devId));
        }
        R r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(data);
        return r;

    }

    @Override
    public R<XiotDevProdDto> getProd(Long prodId) {
        XiotDevProdDto byId = xiotDevProdService.findById(prodId);
        R r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(byId);
        return r;
    }

    @Override
    public R<XiotDevProdDto> getProdByNo(String prodNo) {
        XiotDevProdDto byNo = xiotDevProdService.findByNo(prodNo);
        R r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(byNo);
        return r;
    }
    /**
     * 查询挤出机停机时间
     * @param startTime
     * @param endTime
     * @return
     */
    @Override
    public R<Long> getExtruderDownTimes(LocalDateTime startTime,LocalDateTime endTime){
        List<ExtruderStatus> list= extruderStatusMapper.listByTime(startTime.toString(),endTime.toString());
        //总时间
        Long totalSecond = 0L;
        if(list.size()>0){
            for (ExtruderStatus es : list){
                if(startTime.isBefore(es.getStartTime()) && es.getEndTime().isBefore(endTime)){//查询的时间段包含停机时间
                    totalSecond = totalSecond + es.getDownSeconds();
                }else if(es.getStartTime().isBefore(startTime) && endTime.isBefore(es.getEndTime())){//停机时间包含查询时间段
                    Duration duration = Duration.between(startTime, endTime);
                    int seconds = Math.toIntExact(duration.getSeconds());//停机时间（秒）
                    totalSecond = totalSecond + (long)seconds;
                }else if(es.getStartTime().isBefore(startTime) && es.getStartTime().isBefore(endTime)){//停机时间在查询时间前，但停机结束时间在查询时间后
                    Duration duration = Duration.between(startTime, es.getEndTime());
                    int seconds = Math.toIntExact(duration.getSeconds());//停机时间（秒）
                    totalSecond = totalSecond + (long)seconds;
                }else{//停机时间在查询开始时间后，停机结束时间在查询结束时间后
                    Duration duration = Duration.between(es.getStartTime(), endTime);
                    int seconds = Math.toIntExact(duration.getSeconds());//停机时间（秒）
                    totalSecond = totalSecond + (long)seconds;
                }
            }
        }
        R r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(totalSecond);
        return r;
    }



    @Override
    public R<List<XiotDevProdTypeVo>> listProdType() {
        //获取有设备的产品品类
        UserDomain domain = getUserDomain();
        //获取权限列表
        List<Long> permIdList = xiotDevPermsService
                .getPermList(XiotDevConstant.DEV_PERM_TYPE_DEVICE, domain);
        if (permIdList.isEmpty()) {
            return new R<>(Collections.emptyList());
        }
        QueryWrapper<XiotDevDevice> qw = Wrappers.<XiotDevDevice>query().in("device.id", permIdList);
        //获取所有品类父级+子级
        List<XiotDevProdTypeVo> voList = xiotDevProdTypeService.getHaveDeviceProdType(qw);
        return new R<>(R.SUCCESS, "【获取产品类型列表】成功", voList);

    }

    protected UserDomain getUserDomain() {
        UserDomain domain = new UserDomain();
        domain.setUserId(BizContext.getUserId());
        domain.setTenantId(BizContext.getTenantId());
        domain.setRoleList(BizContext.getRoleList());
        domain.setGroupList(BizContext.getGroupIdList());
        return domain;
    }

    @Override
    public R<Page<XiotDevDeviceDto>> listDev(Long current, Long size, Long prodId) {
        Page<XiotDevDeviceDto> page = deviceService.pageDev(new Page<>(current, size), prodId);

        R r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(page);
        return r;
    }

    @Override
    public R<Page<XiotDevDeviceVo>> pageDevice(Long current, Long size, XiotDevDeviceVo xiotDevDeviceVo) {
        UserDomain domain = getUserDomain();
        Page<XiotDevDeviceVo> page = deviceService.pageDevice(new Page<>(current, size), xiotDevDeviceVo, domain);
        return new R<>(page);
    }


    @Override
    public R<XiotDevDeviceDto> getDev(String devNo) {
        XiotDevDeviceDto byNo = xiotDevDeviceMapper.findByNo(devNo);
        R r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(byNo);
        return r;
    }

    @Override
    public Long getDevIdByDevNo(String devNo) {
        return xiotDevDeviceMapper.findIdByDevNo(devNo);
    }

    @Override
    public Long getProdIdByNo(String prodNo) {
        return xiotDevDeviceMapper.getProdIdByNo(prodNo);
    }

    @Override
    public R listProdModel(Long prodId) {

//        List<XiotDevProdModel> list = prodModelService.list(Wrappers.<XiotDevProdModel>lambdaQuery().eq(XiotDevProdModel::getProdId, prodId));
//        List <XiotDevProdModelVo> xiotDevProdModelVos = BeanCopyUtil.copyListProperties ( list , XiotDevProdModelVo :: new );

        XiotDevProdModel prodModel = prodModelService.getLatestProdModel(prodId);

        XiotDevProdModelVo xiotDevProdModelVo = BeanUtil.copyProperties(prodModel, XiotDevProdModelVo.class);

        R r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(xiotDevProdModelVo);
        return r;
    }

    @Override
    public R getProdModelListByDevId(int current,
                                     int size, ArrayList<Long> devIds) {

        List<XiotDevProdModelDataVo> byDevIds = xiotDevProdModelService.getByDevIds(devIds);

        Page<XiotDevProdModelDataVo> page = new Page<>();
        List<XiotDevProdModelDataVo> pageList = new ArrayList<>();
        int pageCount = byDevIds.size();
        int currId = current > 1 ? (current - 1) * size : 0;
        for (int i = 0; i < size && i < pageCount - currId; i++) {
            pageList.add(byDevIds.get(currId + i));
        }
        page.setSize(size);
        page.setCurrent(current);
        page.setRecords(pageList);
        page.setTotal(pageCount);
        page.setPages(pageCount % 10 == 0 ? pageCount / 10 : pageCount / 10 + 1);
        return new R<>(page);
    }

    @Override
    public R<XiotDevDeviceDto> getDevWithoutTenantId(String devNo) {
        XiotDevDeviceDto byNo = xiotDevDeviceMapper.findByNo(devNo);
        R r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(byNo);
        return r;
    }

    @Override
    public R<String> verifyMqttUser(String username, String password) {
        MqttUser user = mqttUserService.getUserByUsername(username);
        if (user == null) return new R<>(R.FAIL, "该用户名不存在", null);
        String secretPwd = SecureUtil.sha256(password + (user.getSalt() == null ? "" : user.getSalt()));
        if (!secretPwd.equals(user.getPassword())) return new R<>(R.FAIL, "该用户名密码错误", null);
        return new R<>();
    }

    @Override
    public R<List<JSONObject>> getProdModelByProdNo(String tenantId, String prodNo) {
        List<JSONObject> modelProperties = prodUtils.getModelProperties(tenantId, prodNo);
        return new R<>(modelProperties);
    }

    @Override
    public R<Map<Long, XiotDevDeviceDto>> findByIds(Collection<Long> devIds) {
        Map<Long, XiotDevDeviceDto> dtoMap = deviceService.listByIds(devIds).stream().collect(Collectors.toMap(XiotDevDevice::getId, e -> {
            XiotDevDeviceDto deviceDto = new XiotDevDeviceDto();
            deviceDto.setId(e.getId());
            deviceDto.setDevNo(e.getDevNo());
            deviceDto.setDevName(e.getDevName());
            return deviceDto;
        }));
        return new R<>(dtoMap);
    }

    @Override
    public R<Set<Long>> findByDevNameAndProdId(XiotDevDeviceVo deviceVo) {
        LambdaQueryWrapper<XiotDevDevice> qw = Wrappers.<XiotDevDevice>lambdaQuery().like(StrUtil.isNotBlank(deviceVo.getDevName()), XiotDevDevice::getDevName, deviceVo.getDevName())
                .eq(deviceVo.getProdId() != null, XiotDevDevice::getProdId, deviceVo.getProdId())
                .select(XiotDevDevice::getId);
        Set<Long> devIds = deviceService.list(qw).stream().map(XiotDevDevice::getId).collect(Collectors.toSet());
        return new R<>(devIds);
    }

    /**
     * 合并新增和同步操作的RPC实现。此方法负责业务逻辑的编排。
     * @param syncSnapshotVo 包含所有快照信息的VO
     * @return 统一返回结果
     */
    private static final String STATUS_PENDING = "0";// 待同步
    private static final String STATUS_SYNCING = "1";// 同步
    private static final String STATUS_FAILURE = "3";// 同步失败
    @Transactional(rollbackFor = Exception.class)
    public R<String> syncSnapshot(SyncSnapshotVo syncSnapshotVo) {
        try {
            // 1. 创建并保存主表信息
            FaultSnapshot snapshot = new FaultSnapshot();
            snapshot.setSnapshotName(syncSnapshotVo.getSnapshotName());
            snapshot.setSnapshotType(syncSnapshotVo.getSnapshotType());
            snapshot.setStartTime(syncSnapshotVo.getStartTime());
            snapshot.setEndTime(syncSnapshotVo.getEndTime());
            snapshot.setRemark(syncSnapshotVo.getRemark());
            snapshot.setAlarmLogId(syncSnapshotVo.getAlarmLogId());
            snapshot.setSyncType(STATUS_PENDING); // 直接进入同步中
            snapshot.setCreateTime(new Date());
            faultSnapshotService.save(snapshot);

            // 2. 遍历子表详情，查询设备配置并保存子表
            for (SyncSnapshotVo.SyncDetailDto detailDto : syncSnapshotVo.getDetails()) {
                FaultSnapshotDetail detail = new FaultSnapshotDetail();
                detail.setSnapshotId(snapshot.getId());
                detail.setSensorId(detailDto.getSensorId());
                detail.setDataPointId(detailDto.getDataPointId());
                detail.setAlarmConId(detailDto.getAlarmConId());

                EquipmentConfiguration config = equipmentConfigurationService.getOne(
                        Wrappers.<EquipmentConfiguration>lambdaQuery().eq(EquipmentConfiguration::getSubPartId, detailDto.getSubPartId())
                );

                if (config != null) {
                    detail.setSubPartName(config.getSubPartName());
                    detail.setEquipmentName(config.getEquipmentName());
                    detail.setArea(config.getArea());
                    detail.setEquipmentPartName(config.getEquipmentPartName());
                    detail.setSyncType(STATUS_PENDING);
                    snapshot.setSubPartName(config.getSubPartName());
                    snapshot.setEquipmentName(config.getEquipmentName());
                } else {
                    detail.setSyncType(STATUS_FAILURE);
                }
                faultSnapshotDetailService.save(detail);
                faultSnapshotService.updateById(snapshot);
            }
            faultSnapshotService.syncData(snapshot.getId());

            return new R<>("故障快照创建成功，数据同步已开始。", null);

        } catch (Exception e) {
            throw new RuntimeException("创建或同步故障快照失败: " + e.getMessage(), e);
        }
    }

//    @Override
//    public R<SkuAvgEnergyTableVo> getSkuAvgEnergyBySku(String sku) {
//        SkuAvgEnergyTable result = skuAvgEnergyTableService.getOne(
//                new LambdaQueryWrapper<SkuAvgEnergyTable>()
//                        .eq(SkuAvgEnergyTable::getSku, sku)
//                        .eq(SkuAvgEnergyTable::getEndDate, LocalDate.now())
//        );
//        SkuAvgEnergyTableVo skuAvgEnergyTableVo = new SkuAvgEnergyTableVo();
//        BeanUtil.copyProperties(result,skuAvgEnergyTableVo);
//        return new R<>(skuAvgEnergyTableVo);
//    }


    /**
     * 根据subPartId获取设备信息
     * @param subPartId
     * @return
     */
    @Override
    public R<EquipmentConfigurationDto> getEquipmentBySubPartId(String subPartId){
        EquipmentConfiguration equipmentConfiguration = equipmentConfigurationService.getOne(new LambdaQueryWrapper<EquipmentConfiguration>()
                .eq(EquipmentConfiguration::getSubPartId, subPartId));

        EquipmentConfigurationDto equipmentConfigurationDto = null;
        if(null != equipmentConfiguration){
            equipmentConfigurationDto = new EquipmentConfigurationDto();
            BeanCopyUtil.copyProperties(equipmentConfiguration, equipmentConfigurationDto);
        }

        return new R<>(equipmentConfigurationDto);
    }
}
