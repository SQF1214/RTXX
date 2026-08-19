package com.goodyear.xiot.device.srv.web.frontend;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.read.listener.ReadListener;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.device.srv.entity.DataPointConfiguration;
import com.goodyear.xiot.device.srv.entity.SensorConfiguration;
import com.goodyear.xiot.device.srv.service.DataPointConfigurationService;
import com.goodyear.xiot.device.srv.service.SensorConfigurationService;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * <p>
 * 采集点信息表 前端控制器
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
@Slf4j
@RestController
@RequestMapping("/dataPointConfiguration")
public class DataPointConfigurationController {

    @Resource
    private DataPointConfigurationService dataPointConfigurationService;
    @Resource
    private SensorConfigurationService sensorConfigurationService;

    /**
     * 获取采集点列表
     */
    @PostMapping("/list")
    public R<Page<DataPointConfiguration>> getAllDataPointConfigurations(@RequestParam("current") Long current,
                                                                         @RequestParam("size") Long size,
                                                                         String search) {
        Page<DataPointConfiguration> page = new Page<>(current, size);
        LambdaQueryWrapper<DataPointConfiguration> queryWrapper = new LambdaQueryWrapper<>();
        if (search != null) {
            queryWrapper.and(qw->qw
                    .like(DataPointConfiguration::getDataPointId, search)
                    .or()
                    .like(DataPointConfiguration::getDataPointType, search)
                    .or()
                    .like(DataPointConfiguration::getSensorId, search));
        }

        page = dataPointConfigurationService.page(page, queryWrapper);

        return new R<>(page);
    }

    /**
     * 根据传感器ID获取采集点列表
     */
    @PostMapping("/listBySensorId")
    public R<List<DataPointConfiguration>> listBySensorId(String sensorId) {
        List<DataPointConfiguration> dataPointConfigurations = dataPointConfigurationService.list(
                new LambdaQueryWrapper<DataPointConfiguration>().eq(DataPointConfiguration::getSensorId, sensorId));
        return new R<>(dataPointConfigurations);
    }

    /**
     * 根据ID获取采集点信息
     */
    @GetMapping("/{id}")
    public R<DataPointConfiguration> getDataPointConfigurationById(@PathVariable Integer id) {
        DataPointConfiguration dataPointConfiguration = dataPointConfigurationService.getById(id);
        return new R<>(dataPointConfiguration);
    }

    /**
     * 根据采集点ID获取采集点信息
     */
    @GetMapping("/getDetailsByDataPointId")
    public R<DataPointConfiguration> getDetailsByDataPointId(String dataPointId) {
        DataPointConfiguration dataPointConfiguration = dataPointConfigurationService.getOne(new LambdaQueryWrapper<DataPointConfiguration>()
                .eq(DataPointConfiguration::getDataPointId, dataPointId));
        return new R<>(dataPointConfiguration);
    }

    /**
     * 新增采集点
     */
    @OperatorLog(operation = "新增采集点", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @PostMapping("/add")
    public R createDataPointConfiguration(@RequestBody DataPointConfiguration dataPointConfiguration) {

        checkDataPointId(dataPointConfiguration.getDataPointId(), null);
        DataPointConfiguration oldDataPointConfiguration = dataPointConfigurationService.getOne(
                new LambdaQueryWrapper<DataPointConfiguration>()
                        .eq(DataPointConfiguration::getDataPointId, dataPointConfiguration.getDataPointId()));
        if(null != oldDataPointConfiguration){
            throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("采集点ID 已存在"));
        }

        dataPointConfigurationService.save(dataPointConfiguration);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 更新采集点
     */
    @OperatorLog(operation = "更新采集点", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @PostMapping("/update")
    public R updateDataPointConfiguration(@RequestBody DataPointConfiguration dataPointConfiguration) {

        checkDataPointId(dataPointConfiguration.getDataPointId(), null);
        DataPointConfiguration oldDataPointConfiguration = dataPointConfigurationService.getOne(
                new LambdaQueryWrapper<DataPointConfiguration>()
                        .eq(DataPointConfiguration::getDataPointId, dataPointConfiguration.getDataPointType()));
        if(null != oldDataPointConfiguration && !oldDataPointConfiguration.getId().equals(dataPointConfiguration.getId())){
            throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("采集点ID 已存在"));
        }

        dataPointConfigurationService.updateById(dataPointConfiguration);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 删除采集点
     */
    @OperatorLog(operation = "删除采集点", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @GetMapping("/delete/{id}")
    public R deleteDataPointConfiguration(@PathVariable Integer id) {
        dataPointConfigurationService.removeById(id);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 导出采集点
     * @param response
     * @param search
     * @return
     * @throws IOException
     */
    @OperatorLog(operation = "导出采集点", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @GetMapping("/export")
    public R export(HttpServletResponse response, String search) throws IOException {
        QueryWrapper<DataPointConfiguration> queryWrapper = new QueryWrapper<>();
        if (search != null) {
            queryWrapper.like("data_point_id", search.trim());
        }
        List<DataPointConfiguration> list = dataPointConfigurationService.list(queryWrapper);
        String format = DateUtil.format(LocalDateTime.now(), "yyyyMMddHHmmssSSS");
        File file = FileUtil.file(System.getProperty("user.dir") + File.separator + format + "-dataPoint.csv");
        try {
            EasyExcelFactory.write(file, DataPointConfiguration.class)
                    .excelType(ExcelTypeEnum.CSV)
                    .sheet("采集点表")
                    .doWrite(list);

            EquipmentConfigurationController.setOutputStream(response, Files.newInputStream(file.toPath()), "DataPoint-" + format);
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
     * 获取采集点导入模版
     * @param response
     * @return
     * @throws IOException
     */
    @GetMapping("/downTemplate")
    public R downTemplate(HttpServletResponse response) throws IOException {
        EquipmentConfigurationController.setOutputStream(response, this.getClass().getResourceAsStream("/templates/DataPoint-Template.csv"),
                "DataPoint-Template");

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 导入采集点
     * @param file
     * @return
     */
    @OperatorLog(operation = "导入采集点", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @PostMapping("/upload")
    public R uploadFile(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("文件为空！"));
        }

        try {
            // 解析 Excel 文件
            List<DataPointConfiguration> pointConfigurationArrayList = new ArrayList<>();
            EasyExcelFactory.read(file.getInputStream(), DataPointConfiguration.class, new ReadListener<DataPointConfiguration>() {
                @Override
                public void invoke(DataPointConfiguration dataPointConfiguration, com.alibaba.excel.context.AnalysisContext analysisContext) {

                    Integer currentRow = analysisContext.readRowHolder().getRowIndex() + 1;
                    if(null == dataPointConfiguration.getDataPointId() || dataPointConfiguration.getDataPointId().isEmpty()){
                        throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 采集点ID 不能为空"));
                    }
                    if(null == dataPointConfiguration.getDataPointType() || dataPointConfiguration.getDataPointType().isEmpty()){
                        throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 采集点类型 不能为空"));
                    }
                    if(null == dataPointConfiguration.getSensorId() || dataPointConfiguration.getSensorId().isEmpty()){
                        throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 传感器ID 不能为空"));
                    }
                    checkDataPointId(dataPointConfiguration.getDataPointId(), currentRow);

                    for(DataPointConfiguration d : pointConfigurationArrayList){
                        if(dataPointConfiguration.getDataPointId().equals(d.getDataPointId())){
                            throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 采集点ID<" + dataPointConfiguration.getDataPointId() + "> 重复"));
                        }
                    }

                    DataPointConfiguration oldDataPointConfiguration = dataPointConfigurationService.getOne(
                            new LambdaQueryWrapper<DataPointConfiguration>()
                                    .eq(DataPointConfiguration::getDataPointId, dataPointConfiguration.getDataPointId()));
                    if(null != oldDataPointConfiguration){
                        throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 采集点ID<" + dataPointConfiguration.getDataPointId() + "> 在系统中已存在"));
                    }

                    if(0 == sensorConfigurationService.count(new LambdaQueryWrapper<SensorConfiguration>()
                            .eq(SensorConfiguration::getSensorId, dataPointConfiguration.getSensorId()))){
                        throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg(
                                "第" + currentRow + "行 传感器ID<" + dataPointConfiguration.getSensorId() + "> 在系统中不存在，请检查数据后再尝试"));
                    }

                    pointConfigurationArrayList.add(dataPointConfiguration); // 逐行读取数据
                }

                @Override
                public void doAfterAllAnalysed(com.alibaba.excel.context.AnalysisContext analysisContext) {
                    // 解析完成后插入数据库
                    dataPointConfigurationService.saveBatch(pointConfigurationArrayList);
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

    private void checkDataPointId(String dataPointId, Integer currentRow){
        Pattern pattern = Pattern.compile("^[a-zA-Z0-9-]+$");
        if(!pattern.matcher(dataPointId).matches()){
            String msg = "采集点ID 格式错误";
            if(null != currentRow){
                msg = "第" + currentRow + "行 采集点ID 格式错误";
            }
            throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg(msg));
        }
    }
}