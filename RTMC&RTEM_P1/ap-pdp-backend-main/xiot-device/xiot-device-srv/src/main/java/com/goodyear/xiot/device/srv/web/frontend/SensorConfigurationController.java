package com.goodyear.xiot.device.srv.web.frontend;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.read.listener.ReadListener;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.dto.SensorConfigurationDto;
import com.goodyear.xiot.device.srv.client.ISysTemRcpApi;
import com.goodyear.xiot.device.srv.util.RedisUtil;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDictVo;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.device.srv.entity.DataPointConfiguration;
import com.goodyear.xiot.device.srv.entity.EquipmentConfiguration;
import com.goodyear.xiot.device.srv.entity.SensorConfiguration;
import com.goodyear.xiot.device.srv.mapper.SensorConfigurationMapper;
import com.goodyear.xiot.device.srv.service.DataPointConfigurationService;
import com.goodyear.xiot.device.srv.service.EquipmentConfigurationService;
import com.goodyear.xiot.device.srv.service.SensorConfigurationService;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * <p>
 * 传感器信息表 前端控制器
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
@Slf4j
@RestController
@RequestMapping("/sensorConfiguration")
public class SensorConfigurationController {

    @Resource
    private SensorConfigurationService sensorConfigurationService;
    @Resource
    private SensorConfigurationMapper sensorConfigurationMapper;
    @Resource
    private DataPointConfigurationService dataPointConfigurationService;
    @Resource
    private EquipmentConfigurationService equipmentConfigurationService;
    @Autowired //NOSONAR
    private StringRedisTemplate redisTemplate;
    @Autowired //NOSONAR
    private ISysTemRcpApi sysTemRcpApi;

    /**
     * 获取传感器列表
     */
    @PostMapping("/list")
    public R<Page<SensorConfiguration>> getAllSensorConfigurations(@RequestParam("current") Long current,
                                                                   @RequestParam("size") Long size,
                                                                   String search) {
        Page<SensorConfiguration> page = new Page<>(current, size);
        page = sensorConfigurationMapper.getAllSensorConfigurations(page, search);

        return new R<>(page);
    }

    /**
     * 根据子部件ID获取传感器列表
     */
    @PostMapping("/listBySubPartId")
    public R<List<SensorConfiguration>> listBySubPartId(String subPartId) {
        List<SensorConfiguration> sensorConfigurationList = sensorConfigurationService.list(
                new LambdaQueryWrapper<SensorConfiguration>().eq(SensorConfiguration::getSubPartId, subPartId));
        return new R<>(sensorConfigurationList);
    }

    /**
     * 根据ID获取传感器
     */
    @GetMapping("/{id}")
    public R<SensorConfiguration> getSensorConfigurationById(@PathVariable Integer id) {
        SensorConfiguration sensorConfiguration = sensorConfigurationService.getById(id);

        return new R<>(sensorConfiguration);
    }

    /**
     * 新增传感器
     */
    @OperatorLog(operation = "新增传感器", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @PostMapping("/add")
    public R createSensorConfiguration(@RequestBody SensorConfiguration sensorConfiguration) {

        checkSensorId(sensorConfiguration.getSensorId(), null);
        SensorConfiguration oldSensorConfiguration = sensorConfigurationService.getOne(new LambdaQueryWrapper<SensorConfiguration>()
                .eq(SensorConfiguration::getSensorId, sensorConfiguration.getSensorId()));
        if(null != oldSensorConfiguration){
            throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("传感器ID 已存在"));
        }

        sensorConfigurationService.save(sensorConfiguration);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 更新传感器
     */
    @OperatorLog(operation = "更新传感器", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @PostMapping("/update")
    public R updateSensorConfiguration(@RequestBody SensorConfiguration sensorConfiguration) {

        checkSensorId(sensorConfiguration.getSensorId(), null);

        SensorConfiguration oldSensorConfiguration = sensorConfigurationService.getById(sensorConfiguration.getId());
        if(!oldSensorConfiguration.getSensorId().equals(sensorConfiguration.getSensorId())){
            int i = dataPointConfigurationService.count(new LambdaQueryWrapper<DataPointConfiguration>()
                    .eq(DataPointConfiguration::getSensorId, oldSensorConfiguration.getSensorId()));
            if(i > 0){
                throw new BusinessException(SystemErrorCodeEnum.SYS_ILLEGAL_OPERATION
                        .setMsg("该传感器下已绑定采集点，无法修改传感器ID，请删除采集点后再尝试"));
            }

            SensorConfiguration otherSensorConfiguration = sensorConfigurationService.getOne(
                    new LambdaQueryWrapper<SensorConfiguration>()
                            .eq(SensorConfiguration::getSensorId, sensorConfiguration.getSensorId()));
            if(null != otherSensorConfiguration){
                throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("传感器ID 已存在"));
            }
        }

        sensorConfigurationService.updateById(sensorConfiguration);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 删除传感器
     */
    @OperatorLog(operation = "删除传感器", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @GetMapping("/delete/{id}")
    public R deleteSensorConfiguration(@PathVariable Integer id) {

        SensorConfiguration sensorConfiguration = sensorConfigurationService.getById(id);
        int i = dataPointConfigurationService.count(new LambdaQueryWrapper<DataPointConfiguration>()
                .eq(DataPointConfiguration::getSensorId, sensorConfiguration.getSensorId()));
        if(i > 0){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ILLEGAL_OPERATION.setMsg("该传感器下已绑定采集点，请删除采集点后再尝试"));
        }
        sensorConfigurationService.removeById(id);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 导出传感器
     * @param response
     * @param search
     * @return
     * @throws IOException
     */
    @OperatorLog(operation = "导出传感器", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @GetMapping("/export")
    public R export(HttpServletResponse response, String search) throws IOException {
        Page<SensorConfiguration> page = new Page<>(-1, -1);
        List<SensorConfiguration> list = sensorConfigurationMapper.getAllSensorConfigurations(page, search).getRecords();
        String format = DateUtil.format(LocalDateTime.now(), "yyyyMMddHHmmssSSS");
        File file = FileUtil.file(System.getProperty("user.dir") + File.separator + format + "-sensor.csv");
        try {
            EasyExcelFactory.write(file, SensorConfiguration.class)
                    .excelType(ExcelTypeEnum.CSV)
                    .sheet("传感器表")
                    .doWrite(list);

            EquipmentConfigurationController.setOutputStream(response, Files.newInputStream(file.toPath()), "Sensor-" + format);
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            // 处理完后删除临时文件
            Files.deleteIfExists(file.toPath());
        }

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 获取传感器导入模版
     * @param response
     * @return
     * @throws IOException
     */
    @GetMapping("/downTemplate")
    public R downTemplate(HttpServletResponse response) throws IOException {
        EquipmentConfigurationController.setOutputStream(response, this.getClass().getResourceAsStream("/templates/Sensor-Template.csv"),
                "Sensor-Template.csv");

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 导入传感器
     * @param file
     * @return
     */
    @OperatorLog(operation = "导入传感器", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @PostMapping("/upload")
    public R uploadFile(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("文件为空！"));
        }

        try {
            // 解析 Excel 文件
            List<SensorConfiguration> sensorConfigurationList = new ArrayList<>();
            EasyExcelFactory.read(file.getInputStream(), SensorConfiguration.class, new ReadListener<SensorConfiguration>() {
                @Override
                public void invoke(SensorConfiguration sensorConfiguration, com.alibaba.excel.context.AnalysisContext analysisContext) {

                    Integer currentRow = analysisContext.readRowHolder().getRowIndex() + 1;
                    if(null == sensorConfiguration.getSensorId() || sensorConfiguration.getSensorId().isEmpty()){
                        throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 传感器ID 不能为空"));
                    }
                    if(null == sensorConfiguration.getSensorName() || sensorConfiguration.getSensorName().isEmpty()){
                        throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 传感器名称 不能为空"));
                    }
                    if(null == sensorConfiguration.getSensorType() || sensorConfiguration.getSensorType().isEmpty()){
                        throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 传感器类型 不能为空"));
                    }
                    if(null == sensorConfiguration.getSubPartId() || sensorConfiguration.getSubPartId().isEmpty()){
                        throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 子部件ID 不能为空"));
                    }
                    checkSensorId(sensorConfiguration.getSensorId(), currentRow);

                    for(SensorConfiguration s : sensorConfigurationList){
                        if(sensorConfiguration.getSubPartId().equals(s.getSubPartId())){
                            throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 传感器ID<" + sensorConfiguration.getSensorId() + "> 重复"));
                        }
                    }

                    SensorConfiguration oldSensorConfiguration = sensorConfigurationService.getOne(
                            new LambdaQueryWrapper<SensorConfiguration>()
                                    .eq(SensorConfiguration::getSensorId, sensorConfiguration.getSensorId()));
                    if(null != oldSensorConfiguration){
                        throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 传感器ID<" + sensorConfiguration.getSensorId() + "> 在系统中已存在"));
                    }

                    if(0 == equipmentConfigurationService.count(new LambdaQueryWrapper<EquipmentConfiguration>()
                            .eq(EquipmentConfiguration::getSubPartId, sensorConfiguration.getSubPartId()))){
                        throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg(
                                "第" + currentRow + "行 子部件ID<" + sensorConfiguration.getSubPartId() + "> 在系统中不存在，请检查数据后再尝试"));
                    }

                    sensorConfigurationList.add(sensorConfiguration); // 逐行读取数据
                }

                @Override
                public void doAfterAllAnalysed(com.alibaba.excel.context.AnalysisContext analysisContext) {
                    // 解析完成后插入数据库
                    sensorConfigurationService.saveBatch(sensorConfigurationList);
                }
            }).excelType(ExcelTypeEnum.CSV).sheet().doRead();

            R r = new R();
            r.setCode(R.SUCCESS);
            return r;

        } catch (IOException e) {
            log.error(e.toString());

            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("文件上传失败！"));
        }
    }

    /**
     * 获取传感器列表及其状态
     */
    @PostMapping("/listSensorAlarm")
    public R<Page<SensorConfigurationDto>> listSensorAlarm(HttpServletResponse response) {
        List<Map<String,Object>> result = new ArrayList<>();
        //查询所有传感器类型
        List<String> types = sensorConfigurationMapper.getSensorType();
        for (String sensorType : types){
            List<SensorConfigurationDto> sensor = sensorConfigurationMapper.getSensorByType(sensorType);
            if(sensor.size()>0){
                for (SensorConfigurationDto sc : sensor){
                    //通过采集点id取redis实时值
                    List<String> pointIds = sensorConfigurationMapper.getpPointIdBySensorId(sc.getSensorId());
                    if(pointIds != null && pointIds.size()>0){
                        JSONArray latestData = new JSONArray();
                        for (String id : pointIds){
                            String ldata = redisTemplate.opsForValue().get(id);
                            if(StringUtils.isNotBlank(ldata)){
                                JSONObject ljson = JSONObject.parseObject(ldata);
                                ljson.put("dataPointId",id);
                                latestData.add(ljson);
                            }
                        }
                        sc.setLatestData(latestData.toJSONString());
                    }
                }
            }
            Map<String,Object> sensorMap = new HashMap<>();
            sensorMap.put(sensorType,sensor);
            result.add(sensorMap);
        }
        R r = new R();
        r.setCode(R.SUCCESS);
        r.setData(result);
        return r;
    }
    /**
     * 按天、周、月的维度统计传感器报警信息
     */
    @PostMapping("/countSensorByType")
    public R<Page<SensorConfiguration>> countSensorByType(@RequestParam("cycle") String cycle) {
        List<Map<String,Object>> result = sensorConfigurationMapper.countSensorByType(cycle);
        R r = new R();
        r.setCode(R.SUCCESS);
        r.setData(result);
        return r;
    }

    /**
     * 当前、本日、本周、本月的维度统计传感器报警信息
     */
    @GetMapping("/getSensorAlarmByType")
    public R<Page<SensorConfiguration>> getSensorAlarmByType(@RequestParam("cycle") String cycle) {
        List<Map<String,Object>> result = new ArrayList<>();
        if(StringUtils.isBlank(cycle)){
            throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("参数不能为空"));
        }
        LocalDate startDate = null;
        if("day".equals(cycle)){
            startDate = LocalDate.now();
        }else if("week".equals(cycle)){
            startDate =  LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        }else if("month".equals(cycle)){
            startDate = LocalDate.now().with(TemporalAdjusters.firstDayOfMonth());
        }
        List<XiotSystemDictVo> disc = sysTemRcpApi.getDictList(0L,100L,"sensor_type");
        for (XiotSystemDictVo sd:disc){
            Map<String,Object> sMap = sensorConfigurationMapper.getSensorAlarmByType(cycle,sd.getId().toString(),startDate);
            if(sMap==null || sMap.isEmpty()){
                sMap = new HashMap<>();
                sMap.put("general",0);
                sMap.put("serious",0);
                sMap.put("sensorType",sd.getId().toString());
                sMap.put("typeName",sd.getValue());
            }else{
                sMap.put("typeName",sd.getValue());
            }
            result.add(sMap);
        }
        R r = new R();
        r.setCode(R.SUCCESS);
        r.setData(result);
        return r;
    }

    private void checkSensorId(String sensorId, Integer currentRow){
        Pattern pattern = Pattern.compile("^[a-zA-Z0-9-]+$");
        if(!pattern.matcher(sensorId).matches()){
            String msg = "传感器ID 格式错误";
            if(null != currentRow){
                msg = "第" + currentRow + "行 传感器ID 格式错误";
            }
            throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg(msg));
        }
    }
}