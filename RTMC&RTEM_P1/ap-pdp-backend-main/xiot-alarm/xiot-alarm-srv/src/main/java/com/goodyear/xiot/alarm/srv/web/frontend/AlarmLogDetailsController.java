package com.goodyear.xiot.alarm.srv.web.frontend;

import com.alibaba.fastjson.JSON;
import com.goodyear.xiot.alarm.api.model.constant.AlarmErrorCodeEnum;
import com.goodyear.xiot.alarm.api.model.constant.AlarmOperateType;
import com.goodyear.xiot.alarm.srv.entity.AlarmConfiguration;
import com.goodyear.xiot.alarm.srv.entity.AlarmLog;
import com.goodyear.xiot.alarm.srv.entity.AlarmLogDetails;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import com.goodyear.xiot.base.controller.BaseController;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;

import java.time.LocalDateTime;
import java.util.List;
import javax.annotation.Resource;
import javax.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author : TT
 * @date : 2025-07-30
 * @description :
 **/
@Slf4j
@RestController
@RequestMapping(value = "/alarm/gty/detail")
public class AlarmLogDetailsController extends BaseController {

    @Resource
    private AlarmLogDetailsService logDetailsService;
    @Resource
    AlarmConfigurationService alarmConfigurationService;
    @Resource
    private AlarmLogService logService;

    /**
     * 获取告警详情
     *
     * @param alarmLogId
     * @return
     */
    @PostMapping("")
    public R<List<AlarmLogDetails>> detail(@Validated @RequestParam("alarmLogId") Long alarmLogId) {

        List<AlarmLogDetails> logDetailsList = logDetailsService.detailGTY(alarmLogId);

        R<List<AlarmLogDetails>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(logDetailsList);
        return r;
    }

    /**
     * 新增报警明细
     */
    @OperatorLog(operation = "新增报警明细记录", operatorType = OperatorType.ALARM_HANDLING, isBusiness = true)
    @PostMapping("/add")
    public R<?> createAlarmLogDetail(@Valid @RequestBody AlarmLogDetails logDetails) {

        String str = logDetailsService.addDetails(logDetails);

        return new R<>(logDetails,str);
    }

    /**
     * 手动取消报警
     */
    @OperatorLog(operation = "手动取消报警", operatorType = OperatorType.MANUALLY_CANCEL_THE_ALARM, isBusiness = true)
    @PostMapping("/cancelAlarm")
    public R<AlarmLogDetails> cancelAlarm(@Valid @RequestBody AlarmLogDetails logDetails) {

        AlarmLog alarmLog = logService.getById(logDetails.getAlarmLogId());
//        AlarmConfiguration alarmConfiguration = alarmConfigurationService.getById(alarmLog.getAlarmConId());
//        if(null!=alarmConfiguration && alarmConfiguration.getIsEnabled()){
//            throw new BusinessException(AlarmErrorCodeEnum.SYS_DATA_ERR.
//                    setMsg("请关闭报警配置<" + alarmConfiguration.getName() + ">后，再尝试"));
//        }

        //记录报警恢复时间
        alarmLog.setRecoveryTime(LocalDateTime.now());
        logService.updateById(alarmLog);

        //添加报警恢复记录
        AlarmLogDetails recoverAlarmLogDetails = new AlarmLogDetails();
        recoverAlarmLogDetails.setAlarmLogId(logDetails.getAlarmLogId());
        recoverAlarmLogDetails.setOperate(String.valueOf(AlarmOperateType.RECOVER.getCode()));
        recoverAlarmLogDetails.setDescription(logDetails.getDescription());
//        recoverAlarmLogDetails.setDescription(String.valueOf(AlarmOperateType.RECOVER.getDescription()));
        recoverAlarmLogDetails.setIsCancelAlarm(true);
        logDetailsService.addDetails(recoverAlarmLogDetails);

//        //添加报警关闭记录
//        logDetails.setIsCancelAlarm(true);
//        logDetailsService.addDetails(logDetails);

        R<AlarmLogDetails> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(logDetails);
        return r;
    }

    /**
     * 修改报警明细
     */
    @OperatorLog(operation = "修改报警明细记录", operatorType = OperatorType.ALARM_HANDLING, isBusiness = true)
    @PostMapping("/update")
    public R<Long> updateAlarmLogDetail(@RequestBody AlarmLogDetails logDetails) {
        if (logDetails == null || logDetails.getId() == null) {
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("请求参数或主键ID不能为空！"));
        }

        boolean updated = logDetailsService.updateDetails(logDetails);

        return updated ? new R<>(logDetails.getId(), "更新成功") : new R<>(null,"更新失败");
    }

    /**
     * 删除报警明细
     * TODO 应该不可以删除?
     */
    @OperatorLog(operation = "删除报警明细记录", operatorType = OperatorType.ALARM_HANDLING, isBusiness = true)
    @PostMapping("/delete/{id}")
    public R deleteAlarmLogDetail(@PathVariable Integer id) {
        logDetailsService.removeById(id);
        return new R();
    }
}
