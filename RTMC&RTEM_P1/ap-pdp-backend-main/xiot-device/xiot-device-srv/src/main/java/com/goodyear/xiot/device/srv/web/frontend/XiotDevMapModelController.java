package com.goodyear.xiot.device.srv.web.frontend;

import cn.hutool.core.collection.CollectionUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.service.IAlarmRpcApi;
import com.goodyear.xiot.device.api.model.vo.*;
import com.goodyear.xiot.device.srv.base.constant.HistoryEnum;
import com.goodyear.xiot.device.srv.base.constant.ZSConstant;
import com.goodyear.xiot.device.srv.base.controller.DevBaseController;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.XiotDevMapModel;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevMapModelService;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import com.goodyear.xiot.device.srv.store.service.HisDataStorageEngine;
import com.goodyear.xiot.device.srv.util.DeviceUtils;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.srv.web.share.vo.DeviceHistoryShareResVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2021/12/30 23:16
 **/
@Slf4j
@RestController
@RequestMapping("/dev/mapmodel")
@Api(tags = "地图控制器")
public class XiotDevMapModelController extends DevBaseController {

    @Resource
    private XiotDevMapModelService mapModelService;
    @Resource
    private XiotDevDeviceService deviceService;
    @Resource
    private XiotDevDeviceMapper deviceMapper;
    @Resource
    private IAlarmRpcApi alarmRpcApi;
    @Resource
    private HisDataStorageEngine storageEngine;
    @Resource
    private ProdUtils prodUtils;
    @Resource
    private XiotDevPermsService permsService;

    @RequestMapping(value = "/addDevLocation", method = RequestMethod.POST)
    @ApiOperation("新增地图设备点位信息")
    public R<XiotDevMapModelAddVo> addDeviceLocation(@RequestBody @Validated({InsertValidate.class}) XiotDevMapModelAddVo devDeviceVo) {
        mapModelService.addDeviceLocation(devDeviceVo);
        return new R<>(R.SUCCESS, "新增地图设备点位信息成功", devDeviceVo);
    }

    @RequestMapping(value = "/updateDevLocation", method = RequestMethod.POST)
    @ApiOperation("更新地图设备点位信息")
    public R<XiotDevMapModelAddVo> updateDeviceLocation(@Validated @RequestBody XiotDevMapModelAddVo devDeviceVo) {
        mapModelService.updateDeviceLocation(devDeviceVo);
        return new R<>(R.SUCCESS, "更新地图设备点位信息成功", devDeviceVo);

    }

    @RequestMapping(value = "/removeLocation", method = RequestMethod.POST)
    @ApiOperation("删除设备位置信息")
    public R<Long> removeDeviceLocation(@RequestParam("devId") Long devId) {
        mapModelService.removeDeviceLocation(devId);
        return new R<>(R.SUCCESS, "删除设备位置信息成功", devId);

    }

//    @RequestMapping(value = "/getDevAmount", method = RequestMethod.POST)
//    @ApiOperation("获取地图上设备数量")
//    public R<Map<String, Integer>> getDeviceAmount() {
//        UserDomain domain = getUserDomain();
//        List<Long> devIdList = permsService
//                .getPermList(XiotDevConstant.DEV_PERM_TYPE_DEVICE, domain);
//        Map<String, Integer> status = deviceService.getStatus(domain, null, XiotDevConstant.DEV_PERM_TYPE_USER);
//        List<Long> alarmIds = alarmRpcApi.getDevIdList(false).getData();
//        //计算交集数量
//        List<Long> intersection = new ArrayList<>(devIdList);
//        intersection.retainAll(alarmIds);
//        status.put("deviceAlarmAmount", intersection.size());
//        return new R<>(status);
//    }

//    @ApiOperation("获取地图上的设备详情")
//    @RequestMapping(value = "/getDevDetail", method = RequestMethod.POST)
//    @OperatorLog(operation = "设备点击热度日志", operatorType = OperatorType.DATA)
//    public R<XiotDevDeviceVo> getDeviceDetailByDevId(@RequestParam("devId") Long devId) {
//        XiotDevDeviceVo deviceVo = deviceService.findById(devId);
//        List<Long> devIdList = alarmRpcApi.getDevIdList(false).getData();
//        if (devIdList.contains(devId)) {
//            deviceVo.setStatus(DeviceConstant.ALARM);
//            deviceVo.setDeviceMonitorState(DeviceConstant.ALARM);
//        }
//        return new R<>(deviceVo);
//    }

    @ApiOperation("获取地图上的模型")
    @RequestMapping(value = "/getMapModel", method = RequestMethod.POST)
    public R<List<XiotDevMapModel>> getMapModel(@RequestParam("devId") Long devId) {
        List<XiotDevMapModel> mapModelList = mapModelService.getDeviceModelByDevId(devId);
        return new R<>(mapModelList);
    }

    @RequestMapping(value = "/page", method = RequestMethod.POST)
    @ApiOperation("首页地图：获取设备列表")
    public R<Page<DevicePageMapModelVo>> pageDevice(Page<DevicePageMapModelVo> page, @RequestBody XiotDevDeviceVo queryVo) {
        Page<DevicePageMapModelVo> voPage = deviceService.pageMapModelDevice(page, queryVo, getUserDomain());
        return new R<>(voPage);
    }

    @ApiOperation("首页地图：点击弹窗获取最新上报数据")
    @RequestMapping(value = "/getDevModelsData", method = RequestMethod.POST)
    public R<List<MapDevModelDataRespVo>> getDevModelsData(@RequestParam Long devId) {
        List<MapDevModelDataRespVo> devModelsData = mapModelService.getDevModelsData(devId);
        for (MapDevModelDataRespVo devModelsDatum : devModelsData) {
            if (ZSConstant.SSYW.equals(devModelsDatum.getItemName())) {
                XiotDevDeviceDto dto = deviceMapper.findById(devId);
                if (dto.getY0000z() != null) {
                    MapDevModelDataRespVo mapDevModelDataRespVo = new MapDevModelDataRespVo();
                    mapDevModelDataRespVo.setMetric(ZSConstant.Y0000Z);
                    mapDevModelDataRespVo.setType(MetaDataConstant.METADATA_DATATYPE_FLOAT);
                    mapDevModelDataRespVo.setItemName(ZSConstant.ZJGC);
                    mapDevModelDataRespVo.setValue1(Float.parseFloat(devModelsDatum.getValue1().toString()) + dto.getY0000z());
                    mapDevModelDataRespVo.setTimestamp1(devModelsDatum.getTimestamp1());
                    if (devModelsDatum.getValue2() != null) {
                        mapDevModelDataRespVo.setValue2(Float.parseFloat(devModelsDatum.getValue2().toString()) + dto.getY0000z());
                        mapDevModelDataRespVo.setTimestamp2(devModelsDatum.getTimestamp2());
                    }

                    mapDevModelDataRespVo.setUnit("m");
                    devModelsData.add(mapDevModelDataRespVo);
                }
                if (dto.getY0000h() != null) {
                    MapDevModelDataRespVo mapDevModelDataRespVo = new MapDevModelDataRespVo();
                    mapDevModelDataRespVo.setMetric(ZSConstant.Y0000H);
                    mapDevModelDataRespVo.setType(MetaDataConstant.METADATA_DATATYPE_FLOAT);
                    mapDevModelDataRespVo.setItemName(ZSConstant.HJGC);
                    mapDevModelDataRespVo.setValue1(Float.parseFloat(devModelsDatum.getValue1().toString()) + dto.getY0000h());
                    mapDevModelDataRespVo.setTimestamp1(devModelsDatum.getTimestamp1());
                    if (devModelsDatum.getValue2() != null) {
                        mapDevModelDataRespVo.setValue2(Float.parseFloat(devModelsDatum.getValue2().toString()) + dto.getY0000h());
                        mapDevModelDataRespVo.setTimestamp2(devModelsDatum.getTimestamp2());
                    }
                    mapDevModelDataRespVo.setUnit("m");
                    devModelsData.add(mapDevModelDataRespVo);
                }
                break;
            }
        }
        List<MapDevModelDataRespVo> distinctList = devModelsData.stream()
                .collect(Collectors.collectingAndThen(
                        Collectors.toCollection(() -> new TreeSet<>(Comparator.comparing(MapDevModelDataRespVo::getItemName))),
                        ArrayList::new
                ));
        return new R<>(distinctList);
    }

    @RequestMapping(value = "/propData/graph", method = RequestMethod.POST)
    @ApiOperation("首页地图：获取历史数据曲线")
    public R<List<JSONObject>> getPropHistory(@RequestBody @Validated DeviceHistoryResVo2 resVo) {
        XiotDevDeviceDto dto = deviceMapper.findByNo(resVo.getDevNo());
        if ("real".equals(resVo.getType())) {
            List<JSONObject> list = storageEngine.getPropDataGraph(resVo, dto);
            return new R<>(list);
        } else {
            List<JSONObject> propData = storageEngine.getHistoryAvgDataForOneProd(DeviceUtils.convertResVo(resVo, dto)).get(resVo.getDevNo());
            return new R<>(propData);
        }
    }

    @ApiOperation("首页地图：导出历史数据")
    @RequestMapping(value = "/exportPropData", method = RequestMethod.POST)
    public void exportPropData(@RequestBody @Validated DeviceHistoryResVo2 resVo2, HttpServletResponse response) throws IOException {
        XiotDevDeviceDto dto = deviceMapper.findByNo(resVo2.getDevNo());
        List<JSONObject> propData;
        if ("real".equals(resVo2.getType())) {
            storageEngine.exportHistory(DeviceUtils.convertResVo(resVo2, dto), response);
        } else {
            propData = storageEngine.getHistoryAvgDataForOneProd(DeviceUtils.convertResVo(resVo2, dto)).get(resVo2.getDevNo());
            HistoryEnum historyEnum = HistoryEnum.getByType(resVo2.getType());
            File file = DeviceUtils.exportOneDevicePropData(propData, dto, prodUtils.getModelProperties(BizContext.getTenantIdAsString(), resVo2.getProdNo())
                    , new DeviceUtils.ExportDto(resVo2.getStart(), resVo2.getEnd(), historyEnum));
            DeviceUtils.setOutputStream(response, Files.newInputStream(file.toPath()), historyEnum.getTitle() + ".xlsx");
        }

    }

    @RequestMapping(value = "/mapModelShow", method = RequestMethod.POST)
    @ApiOperation("首页地图：放大获取唯一值")
    public R<List<MapModelVo>> mapModelShow(@RequestBody String body) {
        List<String> array = JSON.parseArray(body, String.class);
        List<MapModelVo> mapModelShow = deviceService.getMapModelShow(array);
        return new R<>(mapModelShow);
    }


    @ApiOperation("数据查看：单类型多设备获取历史数据")
    @RequestMapping(value = "/getHistoryDataForOneProd", method = RequestMethod.POST)
    R<List<JSONObject>> getHistoryDataForOneProd(@RequestBody DeviceHistoryResVo3 resVo3) {
        DeviceHistoryShareResVo resVo = new DeviceHistoryShareResVo();
        resVo.setDevNos(resVo3.getDevNos());
        resVo.setStart(LocalDateTime.of(resVo3.getStart(), LocalTime.MIN));
        resVo.setEnd(LocalDateTime.of(resVo3.getEnd(), LocalTime.MIN));
        if (CollectionUtil.isEmpty(resVo.getDevNos())) return new R<>(Collections.emptyList());
        List<JSONObject> historyDataForOneProd = deviceService.getHistoryDataForOneProd(resVo);
        return new R<>(historyDataForOneProd);
    }

    @RequestMapping(value = "/exportPropDataForDataShow", method = RequestMethod.POST)
    @ApiOperation("数据查看：导出历史数据")
    @OperatorLog(operation = "监测数据导出日志", operatorType = OperatorType.SYSTEM,recordParameter = false)
    public void exportPropDataForDataShow(@RequestBody @Validated DeviceHistoryResVo3 resVo3, HttpServletResponse response) throws IOException {
        DeviceHistoryShareResVo resVo = new DeviceHistoryShareResVo();
        resVo.setDevNos(resVo3.getDevNos());
        resVo.setStart(LocalDateTime.of(resVo3.getStart(), LocalTime.MIN));
        resVo.setEnd(LocalDateTime.of(resVo3.getEnd(), LocalTime.MIN));
        resVo.setSigns(resVo3.getSigns());
        Map<String, List<JSONObject>> propData = null;
        try {
            List<XiotDevDeviceDto> dtos = deviceMapper.findByNos(resVo.getDevNos());
            String prodNo = dtos.get(0).getProdInfo().getProdNo();
            Map<String, XiotDevDeviceDto> dtoMap = dtos.stream().collect(Collectors.toMap(XiotDevDeviceDto::getDevNo, e -> e));
            resVo.setDtoMap(dtoMap);
            resVo.setProdNo(prodNo);
            storageEngine.exportHistory(resVo, response);
        } catch (Exception e) {
            response.setStatus(909);
            //设置contentType防止，中文返回乱码
            response.setContentType("text/html;charset=UTF-8");
            response.getOutputStream().write(JSON.toJSONBytes(new R<>(R.FAIL, "导出异常：" + e.getMessage(), propData)));
            log.error(e.toString());
            
        }
    }

}

