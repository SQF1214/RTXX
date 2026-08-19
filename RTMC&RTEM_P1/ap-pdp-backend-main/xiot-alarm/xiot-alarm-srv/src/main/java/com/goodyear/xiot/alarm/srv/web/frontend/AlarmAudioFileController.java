package com.goodyear.xiot.alarm.srv.web.frontend;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.srv.client.SystemRpcClient;
import com.goodyear.xiot.alarm.srv.entity.AlarmAudioFile;
import com.goodyear.xiot.alarm.srv.entity.AlarmGuidanceFile;
import com.goodyear.xiot.alarm.srv.mapper.AlarmAudioFileMapper;
import com.goodyear.xiot.alarm.srv.service.AlarmAudioFileService;
import com.goodyear.xiot.alarm.srv.service.FileUploadService;
import com.goodyear.xiot.base.controller.BaseController;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 报警音源设置表 前端控制器
 * </p>
 *
 */
@Validated
@Slf4j
@RestController
@RequestMapping("/alarm/alarmAudio")
public class AlarmAudioFileController extends BaseController {

    @Autowired // NOSONAR
    private AlarmAudioFileService alarmAudioFileService;
    @Autowired // NOSONAR
    private FileUploadService fileUploadService;
    @javax.annotation.Resource
    private AlarmAudioFileMapper alarmAudioFileMapper;
    @Autowired // NOSONAR
    private SystemRpcClient systemRpcClient;
    // TODO 目前写死,后续通过配置的方式
    private String uploadPath = "/opt/xiot-v2/jars/files/";


    /**
     * 通用文件上传接口
     * @param file 上传的文件
     * @return 包含文件信息的结果
     */
    @OperatorLog(operation = "上传文件", operatorType = OperatorType.SYSTEM)
    @PostMapping("/upload")
    public R<Map<String,String>> uploadFile(@RequestParam("file") MultipartFile file) {
        Map<String,String> result = fileUploadService.uploadAudioFile(file,uploadPath);
        return new R<>(result);
    }

    /**
     * 文件预览/下载接口
     * @return 包含文件内容的响应实体
     */
    @OperatorLog(operation = "根据id获取音源文件", operatorType = OperatorType.SYSTEM)
    @GetMapping("/view/{id}")
    public ResponseEntity<Resource> viewFileById(@PathVariable Long id) {
        AlarmAudioFile alarmAudioFile = alarmAudioFileMapper.selectById(id);

        return fileUploadService.viewAudioFile(alarmAudioFile);
    }
    /**
     * 根据userid获取当前启用的音源文件
     */
//    @OperatorLog(operation = "获取当前启用的音源文件", operatorType = OperatorType.SYSTEM)
    @GetMapping("/viewFile")
    public ResponseEntity<Resource> viewFileByUserId() {

        AlarmAudioFile alarmAudioFile = alarmAudioFileMapper.getEnableAudioByUserId();
        if(alarmAudioFile == null){
            throw new BusinessException(
                    SystemErrorCodeEnum.SYS_ERR.setMsg("暂无可用音频"));
        }
        return fileUploadService.viewAudioFile(alarmAudioFile);
    }


    /**
     * 新增或修改报警音源设置
     */
    @OperatorLog(operation = "新增报警音源设置", operatorType = OperatorType.SYSTEM)
    @PostMapping("/add")
    public R add(@Valid @RequestBody AlarmAudioFile alarmAudioFile) {
        alarmAudioFile.setCreateTime(LocalDateTime.now());
        alarmAudioFile.setUpdateTime(LocalDateTime.now());
        if(StringUtils.isNotBlank(alarmAudioFile.getIsEnable()) && "1".equals(alarmAudioFile.getIsEnable())) {
            alarmAudioFileMapper.setDisableByUser();
        }
        try {
            Map<Long, String> userMap = systemRpcClient.getUserIdUsernameMap(
                    Collections.singletonList(alarmAudioFile.getUserId())
            );
            alarmAudioFile.setUserName(userMap.get(alarmAudioFile.getUserId()));
        }
        catch (Exception e) {
            log.error("获取用户失败: {}", e.getMessage());
        }
        alarmAudioFileService.save(alarmAudioFile);
        return new R(alarmAudioFile);
    }

    @OperatorLog(operation = "更新报警音源设置", operatorType = OperatorType.SYSTEM)
    @PostMapping("/update")
    public R update(@RequestBody AlarmAudioFile alarmAudioFile) {
        if (alarmAudioFile.getId() == null) {
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("报警音源id 不能为空！"));
        }
        if(StringUtils.isNotBlank(alarmAudioFile.getIsEnable()) && alarmAudioFile.getUserId()>0){
            if("1".equals(alarmAudioFile.getIsEnable())){
                alarmAudioFileMapper.setDisableByUser();
            }
            try {
                Map<Long, String> userMap = systemRpcClient.getUserIdUsernameMap(
                        Collections.singletonList(alarmAudioFile.getUserId()));
                alarmAudioFile.setUserName(userMap.get(alarmAudioFile.getUserId()));
            }
            catch (Exception e) {
                log.error("获取用户失败: {}", e.getMessage());
            }
        }else{
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("参数错误"));
        }
        alarmAudioFileService.updateById(alarmAudioFile);
        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    @OperatorLog(operation = "删除报警音源设置", operatorType = OperatorType.SYSTEM)
    @GetMapping("/delete/{id}")
    public R deleteGuidanceFile(@PathVariable Integer id) {

        alarmAudioFileService.removeById(id);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }
    @OperatorLog(operation = "分页查询报警音源设置", operatorType = OperatorType.SYSTEM)
    @RequestMapping(value = "/page", method = {RequestMethod.POST})
    public R<Page<AlarmAudioFile>> page(@RequestParam(value = "search",required = false) String search,
                                           @RequestParam(value = "current", defaultValue = "0") Long current,
                                           @RequestParam(value = "size", defaultValue = "10") Long size) {

        Page<AlarmAudioFile> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);
        page = alarmAudioFileService.pageByData(page,search);
        return new R<>(page);
    }




}
