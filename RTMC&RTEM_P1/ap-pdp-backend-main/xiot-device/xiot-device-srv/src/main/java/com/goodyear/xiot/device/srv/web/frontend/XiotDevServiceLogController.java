package com.goodyear.xiot.device.srv.web.frontend;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.srv.base.constant.ZSConstant;
import com.goodyear.xiot.device.srv.base.controller.DevBaseController;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevServiceLog;
import com.goodyear.xiot.device.srv.mapper.XiotDevServiceLogMapper;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevServiceLogService;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import com.goodyear.xiot.device.srv.util.ServiceLogUtil;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.dto.DevServiceCallDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDeviceCallServiceDto;
import com.goodyear.xiot.device.api.model.vo.DeviceServiceLogDetailVo;
import com.goodyear.xiot.device.api.model.vo.DeviceServiceVo;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 服务调用记录表 前端控制器
 *
 * @author 余卫青
 * @since 2022-03-04
 */
@RestController
@RequestMapping("/dev/serviceLog")
@Api(tags = "服务调用日志控制器")
public class XiotDevServiceLogController extends DevBaseController {
    @Resource
    private XiotDevServiceLogService serviceLogService;
    @Resource
    private XiotDevServiceLogMapper servicelogMapper;
    @Resource
    private XiotDevDeviceService deviceService;

    @RequestMapping(value = "/getServiceLog", method = RequestMethod.POST)
    @ApiOperation("获取设备运行管理")
    public R<Page<DeviceServiceLogDetailVo>> getServiceLog(Page<DeviceServiceLogDetailVo> page, @RequestBody DeviceServiceVo reqvo) {
        QueryWrapper<DeviceServiceLogDetailVo> queryWrapper = new QueryWrapper<>();
        queryWrapper.like(StrUtil.isNotBlank(reqvo.getDevNo()), "device.dev_no", reqvo.getDevNo());
        queryWrapper.like(StrUtil.isNotBlank(reqvo.getDevName()), "device.dev_name", reqvo.getDevName());
        queryWrapper.eq(StrUtil.isNotBlank(reqvo.getProdNo()), "prod.prod_no", reqvo.getProdNo());
        queryWrapper.eq(reqvo.getType() != null, "servicelog.type", reqvo.getType());
        queryWrapper.between(reqvo.getStart() != null && reqvo.getEnd() != null, "servicelog.complete_time", reqvo.getStart(), reqvo.getEnd());
        queryWrapper.orderByDesc("create_time");
        page = servicelogMapper.pageServiceLog(page, queryWrapper);
        return new R<>(page);
    }

    @RequestMapping(value = "/page", method = RequestMethod.POST)
    @ApiOperation("设备远控列表")
    public R<Page<DeviceServiceVo>> page(@RequestBody DeviceServiceVo reqvo, Page<DeviceServiceVo> page) {
        QueryWrapper<DeviceServiceVo> queryWrapper = new QueryWrapper<>();
        queryWrapper.like(StrUtil.isNotBlank(reqvo.getDevNo()), "device.dev_no", reqvo.getDevNo());
        queryWrapper.like(StrUtil.isNotBlank(reqvo.getDevName()), "device.dev_name", reqvo.getDevName());
        queryWrapper.eq(StrUtil.isNotBlank(reqvo.getProdNo()), "prod.prod_no", reqvo.getProdNo());
        queryWrapper.eq(reqvo.getType() != null, "servicelog.type", reqvo.getType());
        queryWrapper.between(reqvo.getStart() != null && reqvo.getEnd() != null, "servicelog.complete_time", reqvo.getStart(), reqvo.getEnd());
        queryWrapper.eq("device.is_delete", DeviceConstant.NOT_DELETE).eq("prod.is_delete", DeviceConstant.NOT_DELETE);
        // 保存原始分页参数
        long originalSize = page.getSize();
        long originalCurrent = page.getCurrent();
        // 设置为-1，1查询全部
        page.setSize(-1L);
        page.setCurrent(-1L);
        page = servicelogMapper.page(page, queryWrapper,1);
        List<DeviceServiceVo> list = page.getRecords();
        list.sort(Comparator.comparing(DeviceServiceVo::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder())));

        int fromIndex = (int)((originalCurrent - 1) * originalSize);
        int toIndex = Math.min(fromIndex + (int)originalSize, list.size());

        List<DeviceServiceVo> pagedList = list.subList(fromIndex, toIndex);

        page.setSize(originalSize);
        page.setCurrent(originalCurrent);
        page.setRecords(pagedList);
        page.setTotal(list.size()); // 设置总记录数
        return new R<>(page);
    }

    public static final List<String> SEARCH_COMMANDS = new ArrayList<String>() {{ // NOSONAR
        add("READMN"); // NOSONAR
        add("READRtdInterval"); // NOSONAR
        add("READSendRtdInterval"); // NOSONAR
        add("READSystemTime"); // NOSONAR
        add("READICCID"); // NOSONAR
        add("READDC"); // NOSONAR
        add("READVERSION"); // NOSONAR
    }}; // NOSONAR

    @RequestMapping(value = "/sendDevCommand", method = RequestMethod.POST)
    @ApiOperation("发送设备远控任务")
    @OperatorLog(operation = "发送设备远控指令", operatorType = OperatorType.SYSTEM)
    public R<String> sendDevCommand(@RequestBody @Validated({InsertValidate.class}) DevServiceCallDto callDto) {
        String ins = "";
        String taskType = "";
        String cn;
        //查询类参数
        if (callDto.getCallType() == 1) {
            taskType = "查询配置";
            cn = "1075";
            int contains = 0;
            for (String s : callDto.getCommand()) {
                if (!SEARCH_COMMANDS.contains(s)) return new R<>(R.FAIL, s + " 指令不支持", null);
                else contains++;
            }
            if (contains == SEARCH_COMMANDS.size()) ins = "READALL";
            else ins = String.join(";", callDto.getCommand());

            //设置类参数
        } else if (callDto.getCallType() == 2) {
            cn = "1074";
            taskType = "修改配置";
            for (int i = 0; i < callDto.getCommand().size(); i++) {
                String s = callDto.getCommand().get(i);
                if (s.startsWith("MN=")) {
                    return new R<>(R.FAIL, "暂不允许修改设备编码", null);
                } else if (s.startsWith("RtdInterval=")) {
                    int interval = Integer.parseInt(s.split("=")[1]);
                    if (interval < 60) return new R<>(R.FAIL, "采集周期最小为60s", null);
                    else if (interval > 99999999) return new R<>(R.FAIL, "采集周期最大限制为8位数", null);
                    else if (interval >= 3600 && (interval % 3600 != 0))
                        return new R<>(R.FAIL, "当采集周期大于3600时，需被3600整除", null);
                } else if (s.startsWith("SendRtdInterval=")) {
                    int interval = Integer.parseInt(s.split("=")[1]);
                    if (interval < 60) return new R<>(R.FAIL, "发送周期最小为60s", null);
                    else if (interval > 99999999) return new R<>(R.FAIL, "发送周期最大限制为8位数", null);
                    else if (interval >= 86400 && (interval % 86400 != 0))
                        return new R<>(R.FAIL, "当发送周期大于86400时，需被86400整除", null);
                } else if ("SystemTime".equals(s)) {
                    callDto.getCommand().set(i, "SystemTime=" + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date()));
                } else if (s.startsWith("UpLimit")) {
                    String[] split = s.split(";");
                    if (split.length != 3) return new R<>(R.FAIL, "设置检测阈值指令组合错误", null);
                    else {
                        Integer upLimit = Integer.parseInt(split[0].split("=")[1]);
                        Integer setInterval = Integer.parseInt(split[2].split("=")[1]);
                        if (upLimit < 100 || upLimit > 1000) return new R<>(R.FAIL, "上限范围要求在100-1000以内", null);
                        else if (setInterval < 30 || setInterval > 600)
                            return new R<>(R.FAIL, "周期要求在30-600以内", null);
                    }
                } else if (!"ReSet".equals(s)) return new R<>(R.FAIL, s + " 指令不支持", null);
            }
            ins = String.join(";", callDto.getCommand());

        } else return new R<>(R.FAIL, "调用类型传入错误", null);
        List<XiotDevDeviceDto> dtos = deviceService.findByNos(callDto.getDevNos());
        StringBuilder errorMsg = new StringBuilder();
        for (XiotDevDeviceDto dto : dtos) {
            //检查是否有待执行的命令：每次只允许执行一条命令
            int count = serviceLogService.count(Wrappers.<XiotDevServiceLog>lambdaQuery().eq(XiotDevServiceLog::getDevNo, dto.getDevNo()).eq(XiotDevServiceLog::getType, DeviceConstant.SERVICE_LOG_NOT_COMPLETE_TYPE)
                    .eq(XiotDevServiceLog::getSrvType, DeviceConstant.SERVICE_SRV_TYPE_BY_USER));
            if (count > 1) {
                errorMsg.append("设备").append(dto.getDevName()).append("有一条未执行完成的指令，无法下发其他指令;");
                continue;
            }
            XiotDeviceCallServiceDto vo = new XiotDeviceCallServiceDto();
            vo.setDevNo(dto.getDevNo());
            vo.setServiceSign(ProdUtils.SNED_COMMAND_SERV_SIGN);
            Map<String, Object> param = new HashMap<>();
            param.put("PW", dto.getPassword());
            param.put("CN", cn);
            param.put("INS", ins);
            param.put("taskType", taskType);
            vo.setParam(param);
            deviceService.callServiceBySign(vo);
        }
        if (StrUtil.isNotBlank(errorMsg.toString()))
            return new R<>("205", errorMsg.append("其他指令下发成功").toString(), null);
        else return new R<>(ins, "全部指令下发成功");
    }

    @RequestMapping(value = "/getServiceLogDetail", method = RequestMethod.POST)
    @ApiOperation("获取设备远控日志详情")
    public R<Page<DeviceServiceLogDetailVo>> getServiceLogDetail(@RequestBody @Validated DevServiceCallDto callDto, Page<DeviceServiceLogDetailVo> page) {
        QueryWrapper<DeviceServiceLogDetailVo> queryWrapper = new QueryWrapper<>();
        queryWrapper.in("dev_no", callDto.getDevNos());
        queryWrapper.eq("taskType", callDto.getCallType() == 1 ? "查询配置" : "修改配置");
        queryWrapper.between(callDto.getStart() != null && callDto.getEnd() != null, "complete_time", callDto.getStart(), callDto.getEnd());
        Page<DeviceServiceLogDetailVo> voPage = servicelogMapper.detail(page, queryWrapper);
        return new R<>(voPage);
    }

    @ApiOperation("添加设备到防汛白名单")
    @RequestMapping(value = "/addToFXWhiteList", method = RequestMethod.POST)
    @OperatorLog(operation = "添加设备到防汛白名单", operatorType = OperatorType.SYSTEM)
    public R<List<String>> addToFXWhiteList(@RequestBody String body) {
        List<String> devNos = JSON.parseArray(body).toJavaList(String.class);
        LambdaUpdateWrapper<XiotDevDevice> uw = Wrappers.<XiotDevDevice>lambdaUpdate().set(XiotDevDevice::getIsStartfx, ZSConstant.START_FX)
                .in(CollUtil.isNotEmpty(devNos), XiotDevDevice::getDevNo, devNos);
        deviceService.update(uw);
        return new R<>(devNos);
    }

    @ApiOperation("从防汛白名单中移除设备")
    @OperatorLog(operation = "从防汛白名单中移除设备", operatorType = OperatorType.SYSTEM)
    @RequestMapping(value = "/removeFromFXWhiteList", method = RequestMethod.POST)
    public R<List<String>> removeFromFXWhiteList(@RequestBody String body) {
        List<String> devNos = JSON.parseArray(body).toJavaList(String.class);
        LambdaUpdateWrapper<XiotDevDevice> uw = Wrappers.<XiotDevDevice>lambdaUpdate().set(XiotDevDevice::getIsStartfx, ZSConstant.CLOSE_FX)
                .in(CollUtil.isNotEmpty(devNos), XiotDevDevice::getDevNo, devNos);
        deviceService.update(uw);
        return new R<>(devNos);
    }

    @ApiOperation(value = "获取防汛白名单", notes = "通过isStartfx 来控制是在防汛白名单里面还是不在防汛白名单里面")
    @RequestMapping(value = "/getWhiteList", method = RequestMethod.POST)
    public R<Page<DeviceServiceVo>> getWhiteList(Page<DeviceServiceVo> page, @RequestBody @Validated DeviceServiceVo reqvo) {
        QueryWrapper<DeviceServiceVo> qw = new QueryWrapper<>();
        qw.like(StrUtil.isNotBlank(reqvo.getDevNo()), "device.dev_no", reqvo.getDevNo());
        qw.like(StrUtil.isNotBlank(reqvo.getDevName()), "device.dev_name", reqvo.getDevName());
        qw.eq(StrUtil.isNotBlank(reqvo.getProdNo()), "prod.prod_no", reqvo.getProdNo());
        qw.eq(reqvo.getType() != null, "servicelog.type", reqvo.getType());
        qw.between(reqvo.getStart() != null && reqvo.getEnd() != null, "servicelog.complete_time", reqvo.getStart(), reqvo.getEnd());
        qw.eq(reqvo.getIsStartfx() != null, "device.is_startfx", reqvo.getIsStartfx());
        qw.eq("device.is_delete", DeviceConstant.NOT_DELETE).eq("prod.is_delete", DeviceConstant.NOT_DELETE);
        Page<DeviceServiceVo> voPage = servicelogMapper.page(page, qw, DeviceConstant.SERVICE_SRV_TYPE_BY_FX);
        return new R<>(voPage);

    }

    @ApiOperation("开启防汛")
    @RequestMapping(value = "/startFx", method = RequestMethod.GET)
    @OperatorLog(operation = "开启防汛", operatorType = OperatorType.SYSTEM)
    public R<String> startFx() {
        return deviceService.startFx();
    }

    @ApiOperation("关闭防汛")
    @OperatorLog(operation = "关闭防汛", operatorType = OperatorType.SYSTEM)
    @RequestMapping(value = "/closeFx", method = RequestMethod.GET)
    public R<String> closeFx() {
        return deviceService.closeFx();
    }

    @ApiOperation("获取防汛状态")
    @RequestMapping(value = "/getFxStatus", method = RequestMethod.GET)
    public R<String> getFxStatus() {
        return serviceLogService.getFxStatus();
    }

    @ApiOperation("添加设备到校时白名单")
    @RequestMapping(value = "/addToTimingList", method = RequestMethod.POST)
    @OperatorLog(operation = "添加设备到校时白名单", operatorType = OperatorType.SYSTEM)
    public R<List<String>> addToTimingList(@RequestBody String body) {
        List<String> devNos = JSON.parseArray(body).toJavaList(String.class);
        if (CollUtil.isNotEmpty(devNos)) {
            LambdaUpdateWrapper<XiotDevDevice> uw = Wrappers.<XiotDevDevice>lambdaUpdate().set(XiotDevDevice::getIsTiming, ZSConstant.START_TIMING)
                    .in(XiotDevDevice::getDevNo, devNos);
            deviceService.update(uw);
        }
        return new R<>(devNos);
    }

    @ApiOperation("从校时白名单中移除设备")
    @OperatorLog(operation = "从校时白名单中移除设备", operatorType = OperatorType.SYSTEM)
    @RequestMapping(value = "/removeFromTimingList", method = RequestMethod.POST)
    public R<List<String>> removeFromTimingList(@RequestBody String body) {
        List<String> devNos = JSON.parseArray(body).toJavaList(String.class);
        if (CollUtil.isNotEmpty(devNos)) {
            LambdaUpdateWrapper<XiotDevDevice> uw = Wrappers.<XiotDevDevice>lambdaUpdate().set(XiotDevDevice::getIsTiming, ZSConstant.CLOSE_TIMING)
                    .in(CollUtil.isNotEmpty(devNos), XiotDevDevice::getDevNo, devNos);
            deviceService.update(uw);
        }
        return new R<>(devNos);
    }

    @ApiOperation(value = "获取校时白名单", notes = "通过isTiming 来控制是在校时白名单里面还是不在校时白名单里面")
    @RequestMapping(value = "/getTimingList", method = RequestMethod.POST)
    public R<Page<DeviceServiceVo>> getTimingList(Page<DeviceServiceVo> page, @RequestBody @Validated DeviceServiceVo reqvo) {
        QueryWrapper<DeviceServiceVo> qw = new QueryWrapper<>();
        qw.like(StrUtil.isNotBlank(reqvo.getDevNo()), "device.dev_no", reqvo.getDevNo());
        qw.like(StrUtil.isNotBlank(reqvo.getDevName()), "device.dev_name", reqvo.getDevName());
        qw.eq(StrUtil.isNotBlank(reqvo.getProdNo()), "prod.prod_no", reqvo.getProdNo());
        qw.eq(reqvo.getType() != null, "servicelog.type", reqvo.getType());
        qw.between(reqvo.getStart() != null && reqvo.getEnd() != null, "servicelog.complete_time", reqvo.getStart(), reqvo.getEnd());
        qw.eq(reqvo.getIsTiming() != null, "device.is_timing", reqvo.getIsTiming());
        qw.eq("device.is_delete", DeviceConstant.NOT_DELETE).eq("prod.is_delete", DeviceConstant.NOT_DELETE);
        Page<DeviceServiceVo> voPage = servicelogMapper.page(page, qw, DeviceConstant.SERVICE_SRV_TYPE_BY_TIME);
        return new R<>(voPage);

    }

    @ApiOperation("设备手动下发校时指令")
    @RequestMapping(value = "/timing", method = RequestMethod.GET)
    @OperatorLog(operation = "手动校时", operatorType = OperatorType.SYSTEM)
    public R<String> sendTimingCommandByUser() {
        //判断是否有未完成的校时任务，有的话不允许重复下发
        Integer count = servicelogMapper.selectCount(Wrappers.<XiotDevServiceLog>lambdaQuery()
                .eq(XiotDevServiceLog::getSrvType, DeviceConstant.SERVICE_SRV_TYPE_BY_TIME)
                .eq(XiotDevServiceLog::getType, DeviceConstant.SERVICE_LOG_NOT_COMPLETE_TYPE));
        if (count > 0) {
            return new R<>(R.FAIL, "存在未完成的校时指令，不允许重复下发");
        }
        deviceService.sendTimingCommand("手动校时", e -> ServiceLogUtil.sendSuccessRecord(e, DeviceConstant.SERVICE_SRV_TYPE_BY_TIME));
        return new R<>("校时指令下发成功");
    }
}
