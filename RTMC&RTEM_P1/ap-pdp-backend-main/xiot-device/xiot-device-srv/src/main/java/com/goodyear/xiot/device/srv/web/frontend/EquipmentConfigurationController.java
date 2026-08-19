package com.goodyear.xiot.device.srv.web.frontend;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.read.listener.ReadListener;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.vo.AlarmConditionVo;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.device.api.model.vo.AlarmConditionVo;
import com.goodyear.xiot.device.srv.entity.EquipmentConfiguration;
import com.goodyear.xiot.device.srv.entity.SensorConfiguration;
import com.goodyear.xiot.device.srv.service.EquipmentConfigurationService;
import com.goodyear.xiot.device.srv.service.SensorConfigurationService;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import java.util.Collections;

import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.*;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * <p>
 * 设备信息表 前端控制器
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
@Slf4j
@RestController
@RequestMapping("/equipmentConfiguration")
public class EquipmentConfigurationController {

    @Resource
    private EquipmentConfigurationService equipmentConfigurationService;
    @Resource
    private SensorConfigurationService sensorConfigurationService;

    /**
     * 获取设备列表
     */
    @PostMapping("/list")
    public R<Page<EquipmentConfiguration>> getAllEquipmentConfigurations(@RequestParam("current") Long current,
                                                                         @RequestParam("size") Long size,
                                                                         String search) {
        Page<EquipmentConfiguration> page = new Page<>(current, size);
        LambdaQueryWrapper<EquipmentConfiguration> queryWrapper = new LambdaQueryWrapper<>();
        if (search != null) {
            queryWrapper.and(qw->qw
                    .like(EquipmentConfiguration::getSapFunctionalLocation, search)
                    .or()
                    .like(EquipmentConfiguration::getSubPartName, search)
                    .or()
                    .like(EquipmentConfiguration::getSubPartId, search));
        }
        page = equipmentConfigurationService.page(page, queryWrapper);

        return new R<>(page);
    }

    /**
     * 根据ID获取设备
     */
    @GetMapping("/{id}")
    public R<EquipmentConfiguration> getEquipmentConfigurationById(@PathVariable Integer id) {
        EquipmentConfiguration equipmentConfiguration = equipmentConfigurationService.getById(id);
        return new R<>(equipmentConfiguration);
    }

    /**
     * 新增设备
     */
    @OperatorLog(operation = "新增设备", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @PostMapping("/add")
    public R createEquipmentConfiguration(@Valid @RequestBody EquipmentConfiguration equipmentConfiguration) {

        checkSapFunctionalLocation(equipmentConfiguration.getSapFunctionalLocation(), null);
        EquipmentConfiguration oldEquipmentConfiguration = equipmentConfigurationService.getOne(
                new LambdaQueryWrapper<EquipmentConfiguration>()
                .eq(EquipmentConfiguration::getSubPartId, equipmentConfiguration.getSubPartId()));
        if(null != oldEquipmentConfiguration){
            throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("子部件ID 已存在"));
        }

        equipmentSet(equipmentConfiguration, null);
        equipmentConfigurationService.save(equipmentConfiguration);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 更新设备
     */
    @OperatorLog(operation = "更新设备", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @PostMapping("/update")
    public R updateEquipmentConfiguration(@RequestBody EquipmentConfiguration equipmentConfiguration) {

        checkSapFunctionalLocation(equipmentConfiguration.getSapFunctionalLocation(), null);

        EquipmentConfiguration oldEquipmentConfiguration = equipmentConfigurationService.getById(equipmentConfiguration.getId());
        if(!oldEquipmentConfiguration.getSubPartId().equals(equipmentConfiguration.getSubPartId())){
            int i = sensorConfigurationService.count(new LambdaQueryWrapper<SensorConfiguration>()
                    .eq(SensorConfiguration::getSubPartId, oldEquipmentConfiguration.getSubPartId()));
            if(i > 0){
                throw new BusinessException(SystemErrorCodeEnum.SYS_ILLEGAL_OPERATION
                        .setMsg("该设备下已绑定传感器，无法修改子部件ID，请删除传感器后再尝试"));
            }

            EquipmentConfiguration otherEquipmentConfiguration = equipmentConfigurationService.getOne(
                    new LambdaQueryWrapper<EquipmentConfiguration>()
                            .eq(EquipmentConfiguration::getSubPartId, equipmentConfiguration.getSubPartId()));
            if(null != otherEquipmentConfiguration){
                throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("子部件ID 已存在"));
            }
        }

        equipmentSet(equipmentConfiguration, null);
        equipmentConfigurationService.updateById(equipmentConfiguration);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }


    /**
     * 删除设备
     */
    @OperatorLog(operation = "删除设备", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @GetMapping("/delete/{id}")
    public R deleteEquipmentConfiguration(@PathVariable Integer id) {

        EquipmentConfiguration equipmentConfiguration = equipmentConfigurationService.getById(id);
        int i = sensorConfigurationService.count(new LambdaQueryWrapper<SensorConfiguration>()
                .eq(SensorConfiguration::getSubPartId, equipmentConfiguration.getSubPartId()));
        if(i > 0){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ILLEGAL_OPERATION.setMsg("该设备下已绑定传感器，请删除传感器后再尝试"));
        }
        equipmentConfigurationService.removeById(id);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 导出设备
     * @param response
     * @param search
     * @return
     * @throws IOException
     */
    @OperatorLog(operation = "导出设备", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @GetMapping("/export")
    public R export(HttpServletResponse response, String search) throws IOException {


        QueryWrapper<EquipmentConfiguration> queryWrapper = new QueryWrapper<>();
        if (search != null) {
            queryWrapper.like("sap_functional_location", search.trim());
        }
        List<EquipmentConfiguration> list = equipmentConfigurationService.list(queryWrapper);

        String format = DateUtil.format(LocalDateTime.now(), "yyyyMMddHHmmssSSS");

        File file = FileUtil.file(System.getProperty("user.dir") + File.separator + format + "-equipment.csv");
        try {
            EasyExcelFactory.write(file, EquipmentConfiguration.class)
                    .excelType(ExcelTypeEnum.CSV)
                    .sheet("设备表")
                    .doWrite(list);

            setOutputStream(response, Files.newInputStream(file.toPath()), "Equipment-" + format);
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
     * 获取设备导入模版
     * @param response
     * @return
     * @throws IOException
     */
    @GetMapping("/downTemplate")
    public R downTemplate(HttpServletResponse response) throws IOException {
        setOutputStream(response, this.getClass().getResourceAsStream("/templates/Equipment-Template.csv"),
                "Equipment-Template");

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 导入设备
     * @param file
     * @return
     */
    @OperatorLog(operation = "导入设备", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @PostMapping("/upload")
    public R uploadFile(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("文件为空！"));
        }

        try {
            // 解析 Excel 文件
            List<EquipmentConfiguration> equipmentConfigurationArrayList = new ArrayList<>();
            EasyExcelFactory.read(file.getInputStream(), EquipmentConfiguration.class, new ReadListener<EquipmentConfiguration>() {
                @Override
                public void invoke(EquipmentConfiguration equipmentConfiguration, com.alibaba.excel.context.AnalysisContext analysisContext) {

                    Integer currentRow = analysisContext.readRowHolder().getRowIndex() + 1;
                    if(null == equipmentConfiguration.getSapFunctionalLocation() || equipmentConfiguration.getSapFunctionalLocation().isEmpty()){
                        throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 SAP设备功能位置 不能为空"));
                    }
                    if(null == equipmentConfiguration.getSubPartName() || equipmentConfiguration.getSubPartName().isEmpty()){
                        throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 子部件名称 不能为空"));
                    }
                    if(null == equipmentConfiguration.getSubPartId() || equipmentConfiguration.getSubPartId().isEmpty()){
                        throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 子部件ID 不能为空"));
                    }
                    checkSapFunctionalLocation(equipmentConfiguration.getSapFunctionalLocation(), currentRow);

                    for(EquipmentConfiguration e : equipmentConfigurationArrayList){
                        if(equipmentConfiguration.getSubPartId().equals(e.getSubPartId())){
                            throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 子部件ID<" + equipmentConfiguration.getSubPartId() + "> 重复"));
                        }
                    }

                    EquipmentConfiguration oldEquipmentConfiguration = equipmentConfigurationService.getOne(
                            new LambdaQueryWrapper<EquipmentConfiguration>()
                                    .eq(EquipmentConfiguration::getSubPartId, equipmentConfiguration.getSubPartId()));
                    if(null != oldEquipmentConfiguration){
                        throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg("第" + currentRow + "行 子部件ID<" + equipmentConfiguration.getSubPartId() + "> 在系统中已存在"));
                    }

                    equipmentSet(equipmentConfiguration, currentRow);
                    equipmentConfigurationArrayList.add(equipmentConfiguration); // 逐行读取数据
                }

                @Override
                public void doAfterAllAnalysed(com.alibaba.excel.context.AnalysisContext analysisContext) {
                    // 解析完成后插入数据库
                    equipmentConfigurationService.saveBatch(equipmentConfigurationArrayList);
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
     * @param conditionVo 包含 sign 和其他筛选条件的请求体
     * @return R<List<String>> 返回一个字符串列表，代表某个字段的可选项
     */
    @PostMapping("/alarm/condition")
    public R<List<String>> getAlarmConditionOptions(@RequestBody AlarmConditionVo conditionVo) {
        if (conditionVo == null || !StringUtils.hasText(conditionVo.getSign())) {
            return new R<>(Collections.emptyList());
        }

        List<String> options = equipmentConfigurationService.getDistinctValuesByCondition(conditionVo);

        return new R<>(options);
    }

    private void equipmentSet(EquipmentConfiguration equipmentConfiguration, Integer currentRow) {
        String sapFunctionalLocation = equipmentConfiguration.getSapFunctionalLocation();
        String[] split = sapFunctionalLocation.split("-");
        if(split.length < 4){
            String msg = "SAP设备功能位置 格式错误";
            if(null != currentRow){
                msg = "第" + currentRow + "行 SAP设备功能位置 格式错误";
            }
            throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg(msg));
        }

        equipmentConfiguration.setPlant(split[0]);
        equipmentConfiguration.setMu(split[1]);
        equipmentConfiguration.setArea(split[2]);
        equipmentConfiguration.setEquipmentName(split[3]);
        if(null != split[4]){
            equipmentConfiguration.setEquipmentPartName(split[4]);
        }
    }

    public static void setOutputStream(HttpServletResponse response, InputStream in, String fileName) throws IOException {
        // 设置强制下载不打开
        response.setContentType("application/force-download");
        // 设置文件名
        response.setHeader("Content-Disposition", "attachment;fileName=" + new String(fileName.getBytes("gb2312"), "ISO8859-1"));
        try (BufferedInputStream bis = new BufferedInputStream(in);
             OutputStream os = response.getOutputStream();
             BufferedOutputStream bos = new BufferedOutputStream(os)) {
            byte[] buff = new byte[1024];
            int bytesRead;
            while ((bytesRead = bis.read(buff)) != -1) {
                bos.write(buff, 0, bytesRead);
            }
            bos.flush();
        } finally {
            if (in != null) {
                in.close();
            }
        }
    }


    private void checkSapFunctionalLocation(String sapFunctionalLocation, Integer currentRow){
        Pattern pattern = Pattern.compile("^[a-zA-Z0-9-]+$");
        if(!pattern.matcher(sapFunctionalLocation).matches()){
            String msg = "SAP设备功能位置 格式错误";
            if(null != currentRow){
                msg = "第" + currentRow + "行 SAP设备功能位置 格式错误";
            }
            throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR.setMsg(msg));
        }
    }
}