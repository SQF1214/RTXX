package com.goodyear.xiot.alarm.srv.web.frontend;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.vo.AlarmFailureModeVo;
import com.goodyear.xiot.alarm.api.model.vo.AlarmLogVo;
import com.goodyear.xiot.alarm.srv.entity.AlarmFailureMode;
import com.goodyear.xiot.alarm.srv.service.AlarmFailureModeService;
import com.goodyear.xiot.base.controller.BaseController;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import javax.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author : TT
 * @date : 2025-07-22
 * @description :
 **/
@Slf4j
@RestController
@RequestMapping("/alarm/failure/mode")
public class AlarmFailureModeController extends BaseController {

    @Autowired // NOSONAR
    private AlarmFailureModeService alarmFailureModeService;


    /**
     */
    @OperatorLog(operation = "新增故障模式记录", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @PostMapping("/add")
    public R createFailureMode(@Valid @RequestBody AlarmFailureMode alarmFailureMode) {

        alarmFailureModeService.save(alarmFailureMode);

        R r = new R();
        r.setCode(R.SUCCESS);
        r.setData(alarmFailureMode.getFailureModeId());
        return r;
    }

    /**
     */
    @OperatorLog(operation = "更新故障模式记录", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @PostMapping("/update")
    public R updateFailureMode(@RequestBody AlarmFailureMode alarmFailureMode) {

        alarmFailureModeService.updateById(alarmFailureMode);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }


    /**
     */
    @OperatorLog(operation = "删除故障模式记录", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @GetMapping("/delete/{id}")
    public R deleteFailureMode(@PathVariable Integer id) {

        alarmFailureModeService.removeById(id);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    @RequestMapping(value = "/page", method = RequestMethod.POST)
    public R<Page<AlarmFailureMode>> page(@RequestParam(value = "search",required = false) String failureModeName,
                                          @RequestParam(value = "sensorType", required = false) String sensorType,
                                          @RequestParam(value = "current", defaultValue = "0") Long current,
                                          @RequestParam(value = "size", defaultValue = "5") Long size) {

        Page<AlarmFailureMode> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);
        AlarmFailureModeVo failureModeVo = new AlarmFailureModeVo();
        failureModeVo.setFailureModeName(failureModeName);
        failureModeVo.setSensorType(sensorType);
        page = alarmFailureModeService.pageByData(failureModeVo,page);

        return new R<>(page);
    }

    /**
     * 处置建议
     *
     * @param sensorType
     * @return
     */
    @RequestMapping(value = "/suggestion", method = {RequestMethod.GET})
    public R<Map<String,Object>> suggestion(@RequestParam(value = "sensorType", required = false) String sensorType,
                                            @RequestParam(value = "startTime", required = false) String startTime,
                                            @RequestParam(value = "endTime", required = false) String endTime) {
        DateTimeFormatter formatter = DateTimeFormatter.ISO_DATE_TIME; // 使用ISO日期时间格式
        LocalDateTime endDateTime = null;
        LocalDateTime startDateTime = null;
        try {
            if(StringUtils.isNotBlank(startTime)){
                startDateTime = LocalDateTime.parse(startTime, formatter);
            }
            if(StringUtils.isNotBlank(endTime)){
                endDateTime = LocalDateTime.parse(endTime, formatter);
            }
        }catch (Exception e){
            throw new IllegalArgumentException("时间段参数的格式不正确");
        }
        Map<String, Object> result = alarmFailureModeService.getFailureModeStats(sensorType,startDateTime,endDateTime);
        return new R<>(result);
    }




}
