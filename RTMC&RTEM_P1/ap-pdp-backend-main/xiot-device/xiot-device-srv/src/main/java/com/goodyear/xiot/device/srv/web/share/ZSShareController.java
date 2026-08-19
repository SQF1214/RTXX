//package com.goodyear.xiot.device.srv.web.share;
//
//import cn.hutool.core.collection.CollUtil;
//import cn.hutool.core.collection.CollectionUtil;
//import cn.hutool.core.util.StrUtil;
//import com.alibaba.fastjson.JSONObject;
//import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
//import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
//import com.baomidou.mybatisplus.core.metadata.IPage;
//import com.baomidou.mybatisplus.core.toolkit.Wrappers;
//import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
//import com.goodyear.xiot.alarm.api.model.vo.XiotAlarmDateGetVo;
//import com.goodyear.xiot.alarm.api.model.vo.XiotAlarmGetLogVo;
//import com.goodyear.xiot.alarm.api.model.vo.XiotAlarmLogVo;
//import com.goodyear.xiot.alarm.api.service.IAlarmRpcApi;
//import com.goodyear.xiot.device.api.model.dto.*;
//import com.goodyear.xiot.device.api.model.vo.*;
//import com.goodyear.xiot.device.srv.base.constant.HistoryEnum;
//import com.goodyear.xiot.device.srv.base.controller.DevBaseController;
//import com.goodyear.xiot.device.srv.base.dto.UserDomain;
//import com.goodyear.xiot.device.srv.config.inspector.BizContext;
//import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
//import com.goodyear.xiot.device.srv.entity.PsMonitorRange;
//import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
//import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
//import com.goodyear.xiot.device.srv.mapper.XiotDevProdMapper;
//import com.goodyear.xiot.device.srv.service.*;
//import com.goodyear.xiot.device.srv.store.service.HisDataStorageEngine;
//import com.goodyear.xiot.device.srv.util.DeviceUtils;
//import com.goodyear.xiot.device.srv.util.IHisDataStoragePolicyUtil;
//import com.goodyear.xiot.device.srv.util.ProdUtils;
//import com.goodyear.xiot.device.srv.web.share.vo.ProdVo;
//import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
//import com.goodyear.xiot.system.api.operatorLog.OperatorType;
//import com.goodyear.xiot.system.api.service.ISystemRpcApi;
//import com.goodyear.xiot.base.dto.R;
//import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
//import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
//import com.goodyear.xiot.device.api.model.dto.*;
//import com.goodyear.xiot.device.api.model.vo.*;
//import com.goodyear.xiot.device.srv.base.constant.HistoryEnum;
//import com.goodyear.xiot.device.srv.base.controller.DevBaseController;
//import com.goodyear.xiot.device.srv.base.dto.UserDomain;
//import com.goodyear.xiot.device.srv.config.inspector.BizContext;
//import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
//import com.goodyear.xiot.device.srv.entity.PsMonitorRange;
//import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
//import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
//import com.goodyear.xiot.device.srv.mapper.XiotDevProdMapper;
//import com.goodyear.xiot.device.srv.service.*;
//import com.goodyear.xiot.device.srv.store.service.HisDataStorageEngine;
//import com.goodyear.xiot.device.srv.util.DeviceUtils;
//import com.goodyear.xiot.device.srv.util.IHisDataStoragePolicyUtil;
//import com.goodyear.xiot.device.srv.util.ProdUtils;
//import com.goodyear.xiot.device.srv.web.share.vo.DeviceHistoryShareResVo;
//import com.goodyear.xiot.device.srv.web.share.vo.ProdVo;
//import com.goodyear.xiot.device.srv.web.share.vo.RangeVo;
//import com.goodyear.xiot.device.srv.web.share.vo.ZHDeviceShareVo;
//import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
//import com.goodyear.xiot.system.api.operatorLog.OperatorType;
//import com.goodyear.xiot.system.api.service.ISystemRpcApi;
//import io.swagger.annotations.Api;
//import io.swagger.annotations.ApiOperation;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.BeanUtils;
//import org.springframework.http.MediaType;
//import org.springframework.validation.annotation.Validated;
//import org.springframework.web.bind.annotation.*;
//import org.springframework.web.context.request.async.DeferredResult;
//
//import javax.annotation.Resource;
//import javax.servlet.http.HttpServletResponse;
//import java.io.File;
//import java.io.IOException;
//import java.nio.file.Files;
//import java.time.LocalDateTime;
//import java.time.LocalTime;
//import java.util.*;
//import java.util.stream.Collectors;
//
///**
// * @author 余卫青
// * @version 1.0.0
// * @date 2023/10/19 9:17
// * 中山数据共享接口
// **/
//@RestController
//@RequestMapping("/dev/share")
//@Api(tags = "中山数据共享接口")
//@Slf4j
//public class ZSShareController extends DevBaseController {
//    @Resource
//    private XiotDevDeviceMapper deviceMapper;
//    @Resource
//    private XiotDevDeviceService deviceService;
//    @Resource
//    private PsMonitorRangeService rangeService;
//    @Resource
//    private ProdUtils prodUtils;
//    @Resource
//    private HisDataStorageEngine storageEngine;
//    @Resource
//    private IHisDataStoragePolicyUtil policyUtil;
//    @Resource
//    private XiotDevProdMapper prodMapper;
//    @Resource
//    private ISystemRpcApi systemRpcApi;
//    @Resource
//    private PsMonitorPosService posService;
//    @Resource
//    private XiotDevServiceLogService serviceLogService;
//    @Resource
//    private IAlarmRpcApi alarmRpcApi;
//    @Resource
//    private XiotDevProdService prodService;
//    @Resource
//    private XiotDevOfflineService offlineService;
//
//    @ApiOperation("设备台账共享")
//    @PostMapping("/deviceList")
//    @OperatorLog(operation = "获取设备台账", operatorType = OperatorType.DATA, recordParameter = false)
//    public R<Page<ZHDeviceShareVo>> deviceList(Page<XiotDevDevice> page, @RequestBody ZHDeviceShareVo reqVo) {
//        String tenantId = BizContext.getTenantIdAsString();
//        QueryWrapper<XiotDevDevice> qw = new QueryWrapper<>();
//        //只推送已激活的设备
//        qw.eq("device.is_enabled", DeviceConstant.IS_ENABLED);
//        qw.eq(StrUtil.isNotEmpty(reqVo.getSystemtype()), "range3.range_type", reqVo.getSystemtype()).eq(StrUtil.isNotEmpty(reqVo.getProdNo()), "prod.prod_no", reqVo.getProdNo()).eq(StrUtil.isNotEmpty(reqVo.getDeviceOnState()), "device.status", reqVo.getDeviceOnState()).and(StrUtil.isNotEmpty(reqVo.getDevName()), e -> e.like("device.dev_name", reqVo.getDevName()).or().like("pos.pos_name", reqVo.getDevName())).eq(StrUtil.isNotEmpty(reqVo.getProdTypeName()), "prodtype.prod_type_name", reqVo.getProdTypeName()).eq("device.is_delete", DeviceConstant.NOT_DELETE).eq("prod.is_delete", DeviceConstant.NOT_DELETE);
//        qw.and(StrUtil.isNotBlank(reqVo.getDeviceMonitorState()), e -> {
//            if (DeviceConstant.ONLINE.equals(reqVo.getDeviceMonitorState()))
//                e.eq("device.status", DeviceConstant.ONLINE);
//            else if (DeviceConstant.OFFLINE.equals(reqVo.getDeviceMonitorState()))
//                e.eq("device.status", DeviceConstant.OFFLINE);
//            else e.isNotNull("event_id");
//        });
//        if (StrUtil.isNotBlank(reqVo.getLevel1RangeId())) {
//            Set<Long> rangeIds = new HashSet<>();
//            for (String s : reqVo.getLevel1RangeId().split(",")) {
//                Set<PsMonitorRange> temp = rangeService.getChildRange(Long.parseLong(s));
////                rangeIds.addAll(temp.stream().map(PsMonitorRange::getMonitorRangeId).collect(Collectors.toSet()));
//                if (temp != null) {
//                    rangeIds.addAll(
//                            temp.stream()
//                                    .filter(Objects::nonNull)  // 确保过滤掉空对象
//                                    .map(PsMonitorRange::getMonitorRangeId)
//                                    .filter(Objects::nonNull)  // 确保获取的 ID 不为空
//                                    .collect(Collectors.toSet())  // 收集到一个 Set 中
//                    );
//                }
//            }
//            List<PsMonitorRange> allRanges = rangeService.list(); // 获取所有数据对象
//            List<Long>  allIds = allRanges.stream()
//                    .map(PsMonitorRange::getMonitorRangeId)
//                    .filter(Objects::nonNull) // 确保 ID 不为空
//                    .collect(Collectors.toList());
//            allIds.retainAll(rangeIds);
//            if (allIds.size()>0) {
//                qw.in("pos.monitor_range_id", allIds);
//            }
//        }
//        if (StrUtil.isNotBlank(reqVo.getMonitorObj())) {
//            qw.eq("pos.monitor_obj", reqVo.getMonitorObj());
//        }
//        qw.eq(StrUtil.isNotBlank(reqVo.getWsLvel1()), "range1.monitor_range_name", reqVo.getWsLvel1());
//        qw.eq(StrUtil.isNotBlank(reqVo.getWsLvel2()), "range2.monitor_range_name", reqVo.getWsLvel2());
//        qw.eq(StrUtil.isNotBlank(reqVo.getWsLvel3()), "range3.monitor_range_name", reqVo.getWsLvel3());
//        qw.eq(StrUtil.isNotBlank(reqVo.getStreetName()), "pos.street_name", reqVo.getStreetName());
//        Page<ZHDeviceShareVo> resultPage = deviceMapper.deviceShare(page, qw);
//        //做一个监测因子的map加快速度
//        Map<String, List<Map<String, Object>>> jcyzMap = new HashMap<>();
//        for (ZHDeviceShareVo zhDeviceShareVO : resultPage.getRecords()) {
//            //设置频率
//            zhDeviceShareVO.setFrequency(deviceService.getFrequency(zhDeviceShareVO.getProdNo(), zhDeviceShareVO.getDevNo(), tenantId));
//            //设置iccid
//            zhDeviceShareVO.setDeviceIccid(deviceService.getIccid(zhDeviceShareVO.getProdNo(), zhDeviceShareVO.getDevNo(), tenantId));
//            XiotDevicePropDto xiotDevicePropDto = new XiotDevicePropDto();
//            xiotDevicePropDto.setDeviceNo(zhDeviceShareVO.getDevNo());
//            xiotDevicePropDto.setProdNo(zhDeviceShareVO.getProdNo());
//            //设置实时数据
//            List<DevicePropVo> propDataList = deviceService.getPropDataList2(zhDeviceShareVO);
//            zhDeviceShareVO.setRealData(propDataList);
//            //设置监测因子数组
//            jcyzMap.computeIfAbsent(zhDeviceShareVO.getProdNo(), key -> {
//                List<JSONObject> modelProperties = prodUtils.getModelProperties(BizContext.getTenantIdAsString(), zhDeviceShareVO.getProdNo());
//                return modelProperties.stream().filter(e -> !e.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE).equals(MetaDataConstant.METADATA_DATATYPE_STRUCT)).map(e -> {
//                    Map<String, Object> map = new HashMap<>();
//                    map.put(MetaDataConstant.MODEL_NAME, e.getString(MetaDataConstant.MODEL_NAME));
//                    map.put(MetaDataConstant.MODEL_UNIT, e.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS).getString(MetaDataConstant.MODEL_UNIT));
//                    map.put(MetaDataConstant.PROPERTY_SHOW_IN_CHART, e.getBooleanValue(MetaDataConstant.PROPERTY_SHOW_IN_CHART));
//                    return map;
//                }).collect(Collectors.toList());
//            });
//            zhDeviceShareVO.setJcyz(jcyzMap.get(zhDeviceShareVO.getProdNo()));
//        }
//        return new R<>(resultPage);
//
//    }
//    @GetMapping(value = "/getRealData")
//    @ApiOperation("获取设备实时数据")
//    public R<Map<String, List<DevicePropVo>>> getRealData(@RequestParam List<String> devNos) {
//        Map<String, List<DevicePropVo>> data = deviceService.getAllPropDataList(devNos);
//        return new R<>(data);
//    }
//
//    @PostMapping(value = "/getHistoryData")
//    @ApiOperation("获取多个设备属性上报历史数据")
//    public R<Map<String, List<JSONObject>>> getHistoryData(@RequestBody @Validated DeviceHistoryShareResVo resVo) {
//        List<XiotDevDeviceDto> dtos = deviceMapper.findByNos(resVo.getDevNos());
//        resVo.setDtoMap(dtos.stream().collect(Collectors.toMap(XiotDevDeviceDto::getDevNo, e -> e)));
//        Map<String, List<JSONObject>> map = new HashMap<>();
//        Map<String, List<XiotDevDeviceDto>> groupByProdNo = dtos.stream().collect(Collectors.groupingBy(e -> e.getProdInfo().getProdNo()));
//        for (Map.Entry<String, List<XiotDevDeviceDto>> entry : groupByProdNo.entrySet()) {
//            DeviceHistoryShareResVo searchVo = new DeviceHistoryShareResVo();
//            searchVo.setDevNos(entry.getValue().stream().map(XiotDevDeviceDto::getDevNo).collect(Collectors.toList()));
//            searchVo.setProdNo(entry.getKey());
//            searchVo.setStart(resVo.getStart());
//            searchVo.setEnd(resVo.getEnd());
//            Map<String, XiotDevDeviceDto> dtoMap = entry.getValue().stream().collect(Collectors.toMap(XiotDevDeviceDto::getDevNo, e -> e));
//            searchVo.setDtoMap(dtoMap);
//            searchVo.setType(resVo.getType());
//            Map<String, List<JSONObject>> historyData;
//            if ("real".equals(searchVo.getType())) {
//                historyData = policyUtil.getStoragePolicy(BizContext.getTenantIdAsString(), entry.getKey()).getHistoryDataForOneProd(searchVo, true);
//            } else {
//                historyData = storageEngine.getHistoryAvgDataForOneProd(searchVo);
//            }
//            map.putAll(historyData);
//        }
//        return new R<>(map);
//    }
//
//    @PostMapping(value = "/getEventHistoryData")
//    @ApiOperation("获取多个设备事件上报历史数据")
//    public R<Map<String, List<JSONObject>>> getEventHistoryData(@RequestBody @Validated EventHistoryReqVo resVo) {
//        if (resVo.getStart() == null && resVo.getStartTime() == null) {
//            return new R<>(R.FAIL, "请传入开始时间", null);
//        } else if (resVo.getStartTime() == null) {
//            resVo.setStartTime(LocalDateTime.of(resVo.getStart(), LocalTime.MIN));
//        }
//        if (resVo.getEnd() == null && resVo.getEndTime() == null) {
//            return new R<>(R.FAIL, "请传入截至时间", null);
//        } else if (resVo.getEndTime() == null) {
//            resVo.setEndTime(LocalDateTime.of(resVo.getEnd(), LocalTime.MAX));
//        }
//        Map<String, List<JSONObject>> eventHistoryData = storageEngine.getEventHistoryData(resVo);
//        return new R<>(eventHistoryData);
//    }
//
//    @PostMapping(value = "/getEventDataByQuery")
//    @ApiOperation("根据传入条件多个设备事件上报历史数据")
//    public R<Map<String, List<JSONObject>>> getEventDataByQuery(@RequestBody @Validated EventHistoryReqVo resVo) {
//        if (CollectionUtil.isEmpty(resVo.getQueryDtos())) return new R<>(R.FAIL, "请至少传入一个查询条件", null);
//        Map<String, List<JSONObject>> eventHistoryData = storageEngine.getEventHistoryDataByQueryDto(resVo);
//        return new R<>(eventHistoryData);
//    }
//
//    @PostMapping(value = "/getEventLatestData")
//    @ApiOperation("获取多个设备事件上报的最新值")
//    public R<Map<String, JSONObject>> getEventLatestData(@RequestBody @Validated EventHistoryReqVo reqVo) {
//        Map<String, JSONObject> eventLatestData = storageEngine.getEventLatestData(reqVo);
//        return new R<>(eventLatestData);
//    }
//
//    @GetMapping(value = "/getProdList")
//    @OperatorLog(operation = "获取设备类型列表", operatorType = OperatorType.DATA)
//    @ApiOperation("获取设备类型列表")
//    public R<List<ProdVo>> getProdList() {
//        List<ProdVo> prodVoList = prodMapper.getProdVoList();
//        return new R<>(prodVoList);
//    }
//
//    @PostMapping("/getRangeData")
//    @ApiOperation("根据systemtype获取片区数据")
//    @OperatorLog(operation = "根据排水类型获取片区列表", operatorType = OperatorType.DATA, recordParameter = false)
//    public R<List<RangeVo>> getRangeData(@RequestBody PsMonitorPageReqVo reqVo) {
//        List<RangeVo> rangeData = rangeService.getRangeData(reqVo);
//        return new R<>(rangeData);
//    }
//
//    @RequestMapping(value = "/exportPropData", method = RequestMethod.POST)
//    @ApiOperation("设备历史数据导出接口")
//    @OperatorLog(operation = "导出设备数据", operatorType = OperatorType.DATA)
//    public void exportPropData(@RequestBody @Validated DeviceHistoryShareResVo resVo, HttpServletResponse response) throws IOException {
//        Map<String, List<JSONObject>> propData = getHistoryData(resVo).getData();
//        Set<String> prodNos = deviceService.findByNos(resVo.getDevNos()).stream().map(e -> e.getProdInfo().getProdNo()).collect(Collectors.toSet());
//        Map<String, List<JSONObject>> propertiesMap = new HashMap<>();
//        for (String prodNo : prodNos) {
//            propertiesMap.put(prodNo, prodUtils.getModelProperties(BizContext.getTenantIdAsString(), prodNo));
//        }
//        HistoryEnum historyEnum = HistoryEnum.getByType(resVo.getType());
//        File file = DeviceUtils.exportMultiDevicePropData(propData, resVo.getDtoMap(), propertiesMap, new DeviceUtils.ExportDto(resVo.getStart().toLocalDate(), resVo.getEnd().toLocalDate(), historyEnum));
//        DeviceUtils.setOutputStream(response, Files.newInputStream(file.toPath()), historyEnum.getTitle() + ".xlsx");
//    }
//
//    @RequestMapping(value = "/getImage", produces = MediaType.IMAGE_JPEG_VALUE, method = RequestMethod.POST)
//    @ApiOperation("获取图片接口")
//    public byte[] getImage(@RequestParam("path") String path) throws IOException {
//        return systemRpcApi.getImage(path);
//    }
//
//    @RequestMapping(value = "/getPosData", method = RequestMethod.GET)
//    @ApiOperation("获取监测点位信息")
//    @OperatorLog(operation = "获取监测点位信息", operatorType = OperatorType.DATA, recordParameter = false)
//    public R<Page<PsMonitorPosVo>> getPosData(Page<PsMonitorPos> page, @RequestBody PsMonitorPageReqVo reqVo) throws IOException {
//        return new R<>(posService.page(page, reqVo));
//    }
//
//    @RequestMapping(value = "/fxApi", method = RequestMethod.GET)
//    @ApiOperation("开启或关闭防汛接口")
//    @OperatorLog(operation = "开启或关闭防汛", operatorType = OperatorType.DATA)
//    public R<String> fxApi(@RequestParam Boolean isStart) {
//        if (isStart) {
//            return deviceService.startFx();
//        } else {
//            return deviceService.closeFx();
//        }
//    }
//
//    @ApiOperation("获取防汛状态")
//    @RequestMapping(value = "/getFxStatus", method = RequestMethod.GET)
//    @OperatorLog(operation = "获取防汛状态", operatorType = OperatorType.DATA)
//    public R<String> getFxStatus() {
//        return serviceLogService.getFxStatus();
//    }
//
//    @ApiOperation("获取历史告警接口")
//    @RequestMapping(value = "/alarmHistory", method = RequestMethod.POST)
//    @OperatorLog(operation = "获取历史告警接口", operatorType = OperatorType.DATA)
//    public R<Page<XiotAlarmLogVo>> page(@RequestBody AlarmGetLogDto getLogVo, Page<XiotAlarmLogVo> page) {
//        XiotAlarmGetLogVo logVo = new XiotAlarmGetLogVo();
//        BeanUtils.copyProperties(getLogVo, logVo);
//        if (StrUtil.isNotBlank(getLogVo.getDevNo())) {
//            List<XiotDevDevice> list = deviceService.list(Wrappers.<XiotDevDevice>lambdaQuery().like(XiotDevDevice::getDevNo, getLogVo.getDevNo()).select(XiotDevDevice::getId));
//            logVo.setDevIds(list.stream().map(XiotDevDevice::getId).collect(Collectors.toSet()));
//        }
//        Optional.ofNullable(getLogVo.getStartTime()).ifPresent(e -> logVo.setStartTime(LocalDateTime.of(e, LocalTime.MIN)));
//        Optional.ofNullable(getLogVo.getEndTime()).ifPresent(e -> logVo.setEndTime(LocalDateTime.of(e, LocalTime.MAX)));
//        Page<XiotAlarmLogVo> voPage = alarmRpcApi.page(logVo, page.getCurrent(), page.getSize()).getData();
//        setDevNoAndDevName(voPage.getRecords());
//        return new R<>(voPage);
//    }
//
//    private void setDevNoAndDevName(List<XiotAlarmLogVo> records) {
//        if (CollUtil.isNotEmpty(records)) {
//            Set<Long> ids = records.stream().map(XiotAlarmLogVo::getDevId).collect(Collectors.toSet());
//            Map<Long, XiotDevDevice> deviceMap = deviceMapper.selectBatchIds(ids).stream().collect(Collectors.toMap(XiotDevDevice::getId, e -> e));
//            records.forEach(e -> {
//                XiotDevDevice deviceDto = deviceMap.get(e.getDevId());
//                if (deviceDto != null) {
//                    e.setDevName(deviceDto.getDevName());
//                    e.setDevNo(deviceDto.getDevNo());
//                }
//            });
//        }
//    }
//
//    @ApiOperation("获取历史告警接口---收敛查询")
//    @RequestMapping(value = "/alarmHistoryByDate", method = RequestMethod.POST)
//    @OperatorLog(operation = "获取历史告警接口--收敛查询", operatorType = OperatorType.DATA)
//    R<Page<XiotAlarmLogVo>> pageByDate(@Validated @RequestBody XiotAlarmGetLogVo getLogVo, @RequestParam Long current, @RequestParam Long size) {
//        if (StrUtil.isNotBlank(getLogVo.getDevNo())) {
//            LambdaQueryWrapper<XiotDevDevice> qw = Wrappers.<XiotDevDevice>lambdaQuery().like(XiotDevDevice::getDevNo, getLogVo.getDevNo()).select(XiotDevDevice::getId);
//            List<XiotDevDevice> devices = deviceService.list(qw);
//            if (CollUtil.isNotEmpty(devices)) {
//                getLogVo.setDevIds(devices.stream().map(XiotDevDevice::getId).collect(Collectors.toSet()));
//            } else return new R<>(new Page<>(current, size));
//        }
//        Optional.ofNullable(getLogVo.getStart()).ifPresent(e -> getLogVo.setStartTime(LocalDateTime.of(e, LocalTime.MIN)));
//        Optional.ofNullable(getLogVo.getEnd()).ifPresent(e -> getLogVo.setEndTime(LocalDateTime.of(e, LocalTime.MAX)));
//        R<Page<XiotAlarmLogVo>> result = alarmRpcApi.pageByDate(getLogVo, current, size);
//        setDevNoAndDevName(result.getData().getRecords());
//        return result;
//    }
//
//    @ApiOperation("获取指定策略/设备/日期的告警数据---收敛查询")
//    @RequestMapping(value = "/alarmDetailByDate", method = RequestMethod.POST)
//    @OperatorLog(operation = "获取指定策略/设备/日期的告警数据--收敛查询", operatorType = OperatorType.DATA)
//    R<List<XiotAlarmLogVo>> datailByDate(@Validated @RequestBody XiotAlarmDateGetVo getLogVo) {
//        R<List<XiotAlarmLogVo>> result = alarmRpcApi.detailByDate(getLogVo);
//        setDevNoAndDevName(result.getData());
//        return result;
//    }
//
//    @RequestMapping(value = "/prod/list", method = RequestMethod.POST)
//    @ApiOperation("获取产品列表")
//    public R<IPage<XiotDevProdVo>> listProd(Page<XiotDevProdDto> page, @RequestBody XiotDevProdVo xiotDevProdVo) {
//        UserDomain domain = getUserDomain();
//        Page<XiotDevProdVo> voPage = prodService.pageProd(page, xiotDevProdVo, domain);
//        return new R<>(voPage);
//    }
//
//    @GetMapping(value = "/findByDevNo")
//    @ApiOperation("根据设备编码查询设备信息")
//    public R<XiotDevDeviceDto> findByDevNo(@RequestParam String devNo) {
//        XiotDevDeviceDto deviceDto = deviceMapper.findByNo(devNo);
//        return new R<>(deviceDto);
//    }
//
//    @GetMapping(value = "/getPropDataByProdNo")
//    @ApiOperation("查询指定产品下的所有上报过数据的设备的最新数据")
//    public R<Map<String, List<DevicePropVo>>> getPropDataByProdNo(@RequestParam String prodNo) {
//        Map<String, List<DevicePropVo>> propVoList = deviceService.getPropDataByProdNo(prodNo);
//        return new R<>(propVoList);
//    }
//
//    @GetMapping(value = "/getDevListByProdNo")
//    @ApiOperation("查询指定产品下的所有设备的信息")
//    public R<List<XiotDevDevice>> getDevListByProdNo(@RequestParam String prodNo) {
//        List<XiotDevDevice> deviceList = deviceMapper.findByProdNo(prodNo);
//        return new R<>(deviceList);
//    }
//
//    @RequestMapping(value = "/service/callBySign", method = RequestMethod.POST)
//    @ApiOperation("设备服务调用")
//    public DeferredResult<R> callServiceBySign(@Validated @RequestBody XiotDeviceCallServiceDto vo) {
//        return deviceService.callServiceBySign(vo);
//    }
//
//    @RequestMapping(value = "/deviceOffline/page", method = RequestMethod.POST)
//    @ApiOperation("获取设备离线日志")
//    public R<Page<XiotDevOfflineVo>> page(@RequestBody XiotDevOfflineReqVo2 resqVo, Page<XiotDevOfflineVo> page) throws IOException {
//        Page<XiotDevOfflineVo> voPage = offlineService.pageByDate(resqVo, page);
//        return new R<>(voPage);
//    }
//}
