package com.goodyear.xiot.device.srv.web.frontend;


import cn.hutool.core.io.resource.ClassPathResource;
import cn.hutool.core.io.resource.ResourceUtil;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.goodyear.xiot.device.api.model.dto.*;
import com.goodyear.xiot.device.api.model.vo.*;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.constant.ZSConstant;
import com.goodyear.xiot.device.srv.base.controller.DevBaseController;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.mapper.PsMonitorPosMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.store.service.HisDataStorageEngine;
import com.goodyear.xiot.device.srv.util.DeviceUtils;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropSetReplyDto;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.async.DeferredResult;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.constraints.NotEmpty;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.util.*;
import java.util.stream.Collectors;


/**
 * 设备表 前端控制器
 *
 * @author Fredric
 * @since 2021-11-16
 */
@Slf4j
@RestController
@RequestMapping("/dev/device")
@Api(tags = "设备控制器")
public class XiotDevDeviceController extends DevBaseController {
    @Resource
    private XiotDevDeviceService deviceService;
    @Resource
    private XiotDevDeviceMapper deviceMapper;
    @Resource
    private HisDataStorageEngine storageEngine;
    @Resource
    private PsMonitorPosMapper posMapper;
    @Resource
    private ProdUtils prodUtils;

    @RequestMapping(value = "/add", method = RequestMethod.POST)
    @ApiOperation("添加设备")
    @OperatorLog(operation = "创建新设备", operatorType = OperatorType.SYSTEM)
    public R<XiotDevDevice> addDevice(@RequestBody @Validated({InsertValidate.class}) DeviceAddVo deviceAddVo) {
        XiotDevDevice device = deviceService.addDevice(deviceAddVo);
        return new R<>(R.SUCCESS, "【新增设备】成功", device);
    }

    @RequestMapping(value = "/update", method = RequestMethod.POST)
    @ApiOperation("修改设备")
    @OperatorLog(operation = "修改设备", operatorType = OperatorType.SYSTEM)
    public R<DeviceUpdateVo> updateDevice(@RequestBody DeviceUpdateVo deviceUpdateVo) {
        return deviceService.updateDevice(deviceUpdateVo);
    }

    @Resource
    private KafkaTemplate<String, String> kafkaTemplate;


    @RequestMapping(value = "/active/hlw", method = RequestMethod.POST)
    @ApiOperation("批量激活互联网设备")
    public R activeDeviceHLW() {
        LambdaQueryWrapper<XiotDevDevice> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(XiotDevDevice::getDevAccessMode, "HLW");
        List<XiotDevDevice> list = deviceService.list(lambdaQueryWrapper);
        if (list == null || list.isEmpty()) {
            return new R<>(R.FAIL, "无互联网设备");
        }
        list.forEach(xiotDevDevice -> {
            Long id = xiotDevDevice.getId();
            XiotDevDevice devDto = new XiotDevDevice();
            devDto.setId(id);
            devDto.setIsEnabled(DeviceConstant.IS_ENABLED);
            devDto.updateById();
            //往激活topic里面发送消息，通知组件开始接收消息
            sendDeviceActiveMsg(id, true);
        });
        return new R<>(R.SUCCESS, "【批量激活互联网设备】成功");
    }

    @RequestMapping(value = "/active", method = RequestMethod.POST)
    @ApiOperation("激活设备")
    @OperatorLog(operation = "激活设备", operatorType = OperatorType.SYSTEM)
    public R<Long> activeDevice(@RequestParam Long id) {
        XiotDevDevice devDto = new XiotDevDevice();
        devDto.setId(id);
        devDto.setIsEnabled(DeviceConstant.IS_ENABLED);
        devDto.updateById();
        //往激活topic里面发送消息，通知组件开始接收消息
        sendDeviceActiveMsg(id, true);
        return new R<>(R.SUCCESS, "【激活设备】成功", id);
    }

    @RequestMapping(value = "/passive", method = RequestMethod.POST)
    @ApiOperation("冻结设备")
    @OperatorLog(operation = "冻结设备", operatorType = OperatorType.SYSTEM)
    public R<Long> passive(@RequestParam Long id) {
        XiotDevDevice devDto = new XiotDevDevice();
        devDto.setId(id);
        devDto.setIsEnabled(DeviceConstant.NOT_ENABLED);
        devDto.updateById();
        //往激活topic里面发送消息，通知组件不再接收消息
        sendDeviceActiveMsg(id, false);
        return new R<>(R.SUCCESS, "【冻结设备】成功", id);
    }

    private void sendDeviceActiveMsg(Long id, Boolean isEnable) {
        XiotDevDeviceVo deviceVo = deviceService.findById(id);
        DeviceConfDto deviceConfDto = new DeviceConfDto();
        deviceConfDto.setDevNo(deviceVo.getDevNo());
        deviceConfDto.setIsEnable(isEnable);
        deviceConfDto.setProdNo(deviceVo.getProdInfo().getProdNo());
        deviceConfDto.setDevAccessMode(deviceVo.getDevAccessMode());
        deviceConfDto.setTenantId(BizContext.getTenantId());
        kafkaTemplate.send("device-state-update", JSONObject.toJSONString(deviceConfDto));
    }

    @RequestMapping(value = "/delete", method = RequestMethod.POST)
    @ApiOperation("删除设备")
    @OperatorLog(operation = "删除设备", operatorType = OperatorType.SYSTEM)
    public R<Long> deleteDevice(@RequestParam("id") Long id) {
        deviceService.deleteDevice(id);
        return new R<>(R.SUCCESS, "【删除设备】成功", id);
    }

    @ApiOperation("获取设备详情")
    @RequestMapping(value = "/get", method = RequestMethod.POST)
    public R<XiotDevDeviceVo> getDevice(@RequestParam("id") Long id) {
        XiotDevDeviceVo deviceVo = deviceService.findById(id);
        return new R<>(deviceVo);
    }

    @RequestMapping(value = "/status", method = RequestMethod.POST)
    @ApiOperation("设备状态 总数/激活/在线")
    public R<Map<String, Integer>> getStatus() {
        UserDomain domain = getUserDomain();
        Map<String, Integer> map = deviceService.getStatus(domain, null, XiotDevConstant.DEV_PERM_TYPE_USER);
        return new R<>(map);
    }

    @RequestMapping(value = "/propData/history", method = RequestMethod.POST)
    @ApiOperation("获取 单设备 单属性 历史数据")
    public R<List<XiotDevProdModuleDataVo>> getPropHistory(@RequestBody @Validated DeviceHistoryResVo resVo) {
        if (resVo.getSign().equals(ZSConstant.Y0000Z)) {
            XiotDevDeviceDto deviceDto = deviceMapper.findByNo(resVo.getDevNo());
            if (deviceDto.getY0000z() != null) {
                resVo.setSign(ZSConstant.SSYW_SIGN);
                List<XiotDevProdModuleDataVo> returnPage = storageEngine.getPropDataPage(resVo);
                for (XiotDevProdModuleDataVo dataVo : returnPage) {
                    dataVo.setMetric(ZSConstant.Y0000Z);
                    dataVo.setValue(BigDecimal.valueOf(Float.parseFloat(dataVo.getValue().toString()) + deviceDto.getY0000z()).setScale(3, RoundingMode.HALF_UP));
                }
                return new R<>(returnPage);
            } else return new R<>(Collections.emptyList());
        } else if (resVo.getSign().equals(ZSConstant.Y0000H)) {
            XiotDevDeviceDto deviceDto = deviceMapper.findByNo(resVo.getDevNo());
            if (deviceDto.getY0000h() != null) {
                resVo.setSign(ZSConstant.SSYW_SIGN);
                List<XiotDevProdModuleDataVo> returnPage = storageEngine.getPropDataPage(resVo);
                for (XiotDevProdModuleDataVo dataVo : returnPage) {
                    dataVo.setMetric(ZSConstant.Y0000H);
                    dataVo.setValue(BigDecimal.valueOf(Float.parseFloat(dataVo.getValue().toString()) + deviceDto.getY0000h()).setScale(3, RoundingMode.HALF_UP));
                }
                return new R<>(returnPage);
            } else return new R<>(Collections.emptyList());
        }
        return new R<>(storageEngine.getPropDataPage(resVo));
    }

    @RequestMapping(value = "/page", method = RequestMethod.POST)
    @ApiOperation("获取设备列表")
    public R<Page<XiotDevDeviceVo>> pageDevice(@RequestParam("current") Long current, @RequestParam("size") Long size,
                                               @RequestBody XiotDevDeviceVo xiotDevDeviceVo) {
        //获取设备信息
        Page<XiotDevDeviceVo> page = deviceService.pageDevice(new Page<>(current, size), xiotDevDeviceVo, getUserDomain());
        return new R<>(page);
    }

    @RequestMapping(value = "/import", method = RequestMethod.POST)
    @ApiOperation("导入设备")
    @OperatorLog(operation = "通过excel导入设备", operatorType = OperatorType.SYSTEM)
    public R importDevs(@RequestParam Long prodId, @RequestParam("file") MultipartFile file) throws IOException {
        List<DeviceAddVo> xiotDevDevices = DeviceUtils.importDevice(file.getInputStream(), prodId);
        if (CollectionUtils.isNotEmpty(xiotDevDevices)) {
            //判断：检查点位编码是否在平台上已创建，未创建时禁止导入，并提示用户。
            //导入设备的posId
            List<String> inputPosIds = xiotDevDevices.stream().map(DeviceAddVo::getPosId).collect(Collectors.toList());
            //数据库中所有的posId
            List<String> allPosIds = posMapper.selectList(null).stream().map(PsMonitorPos::getPosId).collect(Collectors.toList());
            //过滤出不在数据库中的，此次导入的posId
            List<String> notInPosIds = inputPosIds.stream().filter(item -> !allPosIds.contains(item)).collect(Collectors.toList());
            if (CollectionUtils.isNotEmpty(notInPosIds)) {
                //含不存在监测点位的设备，过滤出存在的设备
                List<DeviceAddVo> inPosDevs = xiotDevDevices.stream().filter(item -> !notInPosIds.contains(item.getPosId())).collect(Collectors.toList());
                deviceService.addDevice(inPosDevs);
                return new R<>(R.FAIL, "【导入】失败："+notInPosIds, notInPosIds.toString());
            } else {
                //添加所有
                deviceService.addDevice(xiotDevDevices);
                return new R<>(R.SUCCESS, "【导入】成功", xiotDevDevices);
            }
        }
        return new R<>(R.FAIL, "未检测到有效数据", null);

/*        List<DeviceAddVo> xiotDevDevices = DeviceUtils.importDevice(file.getInputStream(), prodId);
        if (CollectionUtils.isNotEmpty(xiotDevDevices)) {
            deviceService.addDevice(xiotDevDevices);
            return new R<>(R.SUCCESS, "【导入】成功", xiotDevDevices);
        }
        return new R<>(R.FAIL, "未检测到有效数据", null);*/

    }

    @RequestMapping(value = "/export", method = RequestMethod.POST)
    @ApiOperation("导出设备")
    public void exportDevs(HttpServletResponse response, @RequestBody XiotDevDeviceVo xiotDevDeviceVo) throws IOException {
        List<DeviceExportDto> exportDevice = deviceService.getExportDevice(xiotDevDeviceVo, getUserDomain());
        File file = DeviceUtils.exportDevice(exportDevice, BizContext.getUserId());
        DeviceUtils.setOutputStream(response, Files.newInputStream(file.toPath()), file.getName());
    }

    @RequestMapping(value = "templates", method = RequestMethod.GET)
    @ApiOperation("获取导入设备模板")
    public void getTemplates(HttpServletResponse response) throws IOException {
        InputStream is = ResourceUtil.getResource("templates/device-template.xlsx").openStream();
        DeviceUtils.setOutputStream(response, is, "device-template.xlsx");
    }


    @RequestMapping(value = "/getGatewayDevice", method = RequestMethod.POST)
    @ApiOperation("获取可添加的网关子设备")
    public R<Page<XiotDevDeviceVo>> getGatewayDevice(@RequestParam Long current, @RequestParam Long size,
                                                     @RequestBody XiotDevDeviceVo xiotDevDeviceVo) {
        UserDomain domain = getUserDomain();
        Page<XiotDevDeviceVo> page = deviceService.getGatewayDevice(new Page<>(current, size), xiotDevDeviceVo, domain);
        return new R<>(page);
    }

    @RequestMapping(value = "/addGatewayDevice", method = RequestMethod.POST)
    @ApiOperation("批量添加网关子设备")
    @OperatorLog(operation = "批量添加网关子设备", operatorType = OperatorType.SYSTEM)
    public R<List<Long>> addGatewayDevice(@RequestParam Long devId, @RequestParam @NotEmpty List<Long> gatewayId) {
        UpdateWrapper<XiotDevDevice> uw = new UpdateWrapper<>();
        uw.lambda().set(XiotDevDevice::getGatewayId, devId)
                .in(XiotDevDevice::getId, gatewayId);
        deviceService.update(uw);
        return new R<>(R.SUCCESS, "【添加网关子设备】成功", gatewayId);

    }

    @RequestMapping(value = "/delGatewayDevice", method = RequestMethod.POST)
    @ApiOperation("删除网关子设备")
    @OperatorLog(operation = "删除网关子设备", operatorType = OperatorType.SYSTEM)
    public R<Long> deleteGatewayDevice(@RequestParam Long gatewayId) {
        UpdateWrapper<XiotDevDevice> uw = new UpdateWrapper<>();
        uw.lambda().set(XiotDevDevice::getGatewayId, null)
                .eq(XiotDevDevice::getId, gatewayId);
        deviceService.update(uw);
        return new R<>(R.SUCCESS, "【删除网关子设备】成功", gatewayId);

    }

    @RequestMapping(value = "/getEventData", method = RequestMethod.POST)
    @ApiOperation("事件管理")
    public R<Page<DeviceEventVo>> getEventData(@RequestParam Long current, @RequestParam Long size, @RequestBody @Validated DeviceEventDto dto) {
        Page<DeviceEventVo> page = deviceService.getEventData(new Page<>(current, size), dto);
        return new R<>(page);
    }

    @RequestMapping(value = "/getPropData", method = RequestMethod.POST)
    @ApiOperation("获取设备运行状态")
    public R<List<DevicePropVo>> getPropData(@RequestBody @Validated XiotDevicePropDto dto) {
        List<DevicePropVo> propVos = deviceService.getPropDataList(dto);
        return new R<>(propVos);
    }

    @RequestMapping(value = "/refreshPropData", method = RequestMethod.POST)
    @ApiOperation("刷新某个属性的值")
    public R<DevicePropVo> refreshPropData(@RequestBody @Validated({InsertValidate.class}) XiotDevicePropDto propDto) {
        DevicePropVo propVo = deviceService.getProdDataBySign(propDto);
        return new R<>(propVo);
    }

    @RequestMapping(value = "/controlDevice", method = RequestMethod.POST)
    @ApiOperation("修改设备的属性值")
    public DeferredResult<R<XiotDevPropSetReplyDto>> controlDevice(@RequestBody @Validated({UpdateValidate.class}) XiotDevicePropDto propDto) {
        return deviceService.controlDevice(propDto);

    }

    @RequestMapping(value = "/service/callBySign", method = RequestMethod.POST)
    @ApiOperation("设备服务调用")
    public DeferredResult<R> callServiceBySign(@Validated @RequestBody XiotDeviceCallServiceDto vo) {
        return deviceService.callServiceBySign(vo);
    }

    @RequestMapping(value = "/shadow/get", method = RequestMethod.POST)
    @ApiOperation("获取设备影子")
    public R<JSONObject> getShadow(@RequestParam String prodNo, @RequestParam String devNo) {
        return new R<>(deviceService.getShadow(BizContext.getTenantIdAsString(), prodNo, devNo));
    }

    @Resource(name = "redisStringTemplate")
    private RedisTemplate<String, String> redisTemplate;

    @RequestMapping(value = "/getShareCount", method = RequestMethod.GET)
    @ApiOperation("获取共享接口的调用情况")
    public R<Map<String, String>> getShareCount() {
        Map<String, String> resultMap = new HashMap<>();
        String successKey = "shareSuccess", failKey = "shareFail";
        String shareSuccess = redisTemplate.opsForValue().get(successKey);
        if (shareSuccess == null) {
            redisTemplate.opsForValue().set(successKey, "0");
            shareSuccess = "0";
        }
        resultMap.put(successKey, shareSuccess);
        String shareFail = redisTemplate.opsForValue().get(failKey);
        if (shareFail == null) {
            redisTemplate.opsForValue().set(failKey, "0");
            shareFail = "0";
        }
        resultMap.put(failKey, shareFail);
        return new R<>(resultMap);
    }

    //@RequestMapping(value = "/shadow/set", method = RequestMethod.POST)
    //@ApiOperation("修改设备影子")
    //public R<XiotDevicePropDto> setShadow(@RequestBody @Validated XiotDevicePropDto propDto) {
    //    deviceService.setShadow(propDto);
    //    return new R<>(propDto, "修改成功");
    //}

    @RequestMapping(value = "/getDevConfigYaml", method = RequestMethod.GET)
    @ApiOperation("导出全部设备的yaml配置模板，供组件使用")
    public void getDevConfigYaml(HttpServletResponse response) throws IOException {
        ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
        // 加载YAML文件
        ClassPathResource classPathResource = new ClassPathResource("devConfTemp.yaml");
        JSONObject config = mapper.readValue(classPathResource.getStream(), JSONObject.class);
        JSONObject deviceMap = new JSONObject();
        Page<XiotDevDeviceVo> page = deviceService.getPage(new Page<>(1, -1), Wrappers.<XiotDevDevice>query().eq("is_delete", DeviceConstant.NOT_DELETE)
                .eq("is_enabled", DeviceConstant.IS_ENABLED));
        for (XiotDevDeviceVo record : page.getRecords()) {
            Map<String, Object> devMap = new HashMap<>();
            devMap.put("prodNo", record.getProdInfo().getProdNo());
            devMap.put("tenantId", BizContext.getTenantId());
            devMap.put("devAccessMode", record.getDevAccessMode());
            deviceMap.put(record.getDevNo(), devMap);
        }
        config.getJSONObject("device-conf").put("device-map", deviceMap);
        mapper.writeValue(response.getOutputStream(), config);
    }

}
