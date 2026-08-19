package com.goodyear.xiot.alarm.srv.web.frontend;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.srv.entity.AlarmGuidanceFile;
import com.goodyear.xiot.alarm.srv.service.AlarmGuidanceFileService;
import com.goodyear.xiot.alarm.srv.service.FileUploadService;
import com.goodyear.xiot.base.controller.BaseController;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import java.util.List;
import java.util.Map;
import javax.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * <p>
 * 指导文件表 前端控制器
 * </p>
 *
 * @author SPF
 * @since 2025-07-22
 */
@Validated
@Slf4j
@RestController
@RequestMapping("/alarm/guidance/file")
public class AlarmGuidanceFileController extends BaseController {

    @Autowired // NOSONAR
    private AlarmGuidanceFileService alarmGuidanceFileService;
    @Autowired // NOSONAR
    private FileUploadService fileUploadService;

    // TODO 目前写死,后续通过配置的方式
    private String uploadPath = "/opt/xiot-v2/jars/files/";
//    private String baseAccessPath = "/files/";

    /**
     * 通用文件上传接口
     * @param file 上传的文件
     * @return 包含文件信息的结果
     */
    @OperatorLog(operation = "上传文件", operatorType = OperatorType.SYSTEM)
    @PostMapping("/upload")
    public R<Map<String,String>> uploadFile(@RequestParam("file") MultipartFile file) {
//        Map<String,String> result = fileUploadService.upload(file,uploadPath,baseAccessPath);
        Map<String,String> result = fileUploadService.upload(file,uploadPath);
        return new R<>(result);
    }

    /**
     * 文件预览/下载接口
     * @param filename  文件名 (从URL路径中获取)
     * @return 包含文件内容的响应实体
     */
    @GetMapping("/view/{filename:.+}")
    public ResponseEntity<Resource> viewFile(@PathVariable String filename) {

        return fileUploadService.viewFile(filename,uploadPath);
    }

    /**
     * 创建新的指导文件记录
     */
    @OperatorLog(operation = "新增指导手册记录", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @PostMapping("/add")
    public R createGuidanceFile(@Valid @RequestBody AlarmGuidanceFile alarmGuidanceFile) {

        alarmGuidanceFileService.save(alarmGuidanceFile);
        return new R(alarmGuidanceFile);
    }

    @OperatorLog(operation = "更新指导手册记录", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @PostMapping("/update")
    public R updateGuidanceFile(@RequestBody AlarmGuidanceFile alarmGuidanceFile) {
        if (alarmGuidanceFile.getId() == null) {
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("指导文件id 不能为空！"));
        }
        alarmGuidanceFileService.updateById(alarmGuidanceFile);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    @OperatorLog(operation = "删除指导手册记录", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @GetMapping("/delete/{id}")
    public R deleteGuidanceFile(@PathVariable Integer id) {

        alarmGuidanceFileService.removeById(id);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    @RequestMapping(value = "/page", method = {RequestMethod.GET})
    public R<Page<AlarmGuidanceFile>> page(@RequestParam(value = "search",required = false) String fileName,
                                           @RequestParam(value = "type",required = false) String type,
                                           @RequestParam(value = "current", defaultValue = "0") Long current,
                                           @RequestParam(value = "size", defaultValue = "5") Long size) {

        Page<AlarmGuidanceFile> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);
        page = alarmGuidanceFileService.pageByData(fileName,page,type);
        return new R<>(page);
    }

    @RequestMapping(value = "/getFileName", method = {RequestMethod.GET})
    public R<List<AlarmGuidanceFile>> getFileName(@RequestParam(value = "sensorType") String sensorType) {
        LambdaQueryWrapper<AlarmGuidanceFile> wrapper = new LambdaQueryWrapper<>();
//        wrapper.select(AlarmGuidanceFile::getFileName, AlarmGuidanceFile::getSubPartId,AlarmGuidanceFile::getId);
        if (StringUtils.isNotBlank(sensorType)) {
            wrapper.eq(AlarmGuidanceFile::getSensorType, sensorType);
        }
        List<AlarmGuidanceFile> list = alarmGuidanceFileService.list(wrapper);
        return new R<>(list);
    }
}
