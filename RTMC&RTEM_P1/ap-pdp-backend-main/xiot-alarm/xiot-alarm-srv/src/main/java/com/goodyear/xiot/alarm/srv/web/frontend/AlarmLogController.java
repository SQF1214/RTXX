package com.goodyear.xiot.alarm.srv.web.frontend;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.constant.AlarmBizConstant;
import com.goodyear.xiot.alarm.api.model.constant.AlarmOperateType;
import com.goodyear.xiot.alarm.api.model.vo.AlarmLogVo;
import com.goodyear.xiot.alarm.srv.entity.AlarmConfiguration;
import com.goodyear.xiot.alarm.srv.entity.AlarmLog;
import com.goodyear.xiot.alarm.srv.entity.AlarmLogDetails;
import com.goodyear.xiot.alarm.srv.service.AlarmLogDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import com.goodyear.xiot.base.controller.BaseController;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 报警记录表 前端控制器
 * </p>
 *
 * @author SPF
 * @since 2025-07-24
 */
@RestController
@RequestMapping(value = "/alarm/gty")
public class AlarmLogController extends BaseController {

    @Autowired // NOSONAR
    private AlarmLogService logService;
    @Autowired // NOSONAR
    private AlarmLogDetailsService logDetailsService;

    /**
     * 获取告警列表
     *
     * @param logVo
     * @return
     */
    @RequestMapping(value = "/page", method = RequestMethod.POST)
    public R<Page<AlarmLog>> page(@RequestBody AlarmLogVo logVo,
                                  @RequestParam(value = "current", defaultValue = "0") Long current,
                                  @RequestParam(value = "size", defaultValue = "10") Long size) {

        Page<AlarmLog> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);

        page = logService.pageGTYByDate(logVo, page);
        return new R<>(page);
    }

    /**
     * 根据alarmLogId获取报警信息
     *
     * @param alarmLogId
     * @return
     */
    @RequestMapping(value = "/getById", method = RequestMethod.POST)
    public R<AlarmLog> getById(@RequestParam("alarmLogId") Long alarmLogId) {

        AlarmLog alarmLog = logService.getAlarmLog(alarmLogId);
        if(null!=alarmLog){
            AlarmLogDetails alarmLogDetails = logDetailsService.getOne(new LambdaQueryWrapper<AlarmLogDetails>()
                    .eq(AlarmLogDetails::getAlarmLogId, alarmLogId)
                    .eq(AlarmLogDetails::getProcess, String.valueOf(AlarmOperateType.CREATE.getCode()))
            );

            if(null!=alarmLogDetails && null!=alarmLogDetails.getAlarmLogId()){
                alarmLog.setAlarTime(alarmLogDetails.getCreateTime());
            }
        }

        R<AlarmLog> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(alarmLog);
        return r;
    }

    /**
     * 获取用户告警分类汇总信息
     *
     * @return
     */
    @RequestMapping(value = "/count", method = RequestMethod.POST)
    public R<Map<String, Integer>> count(@RequestBody AlarmLogVo logVo) {
        Map<String, Integer> map = new HashMap<>();

        AlarmLogVo voLevelCommon = cloneVoWithLevel(logVo, AlarmBizConstant.ALARM_LEVEL_COMMON);
        AlarmLogVo voLevelSerious = cloneVoWithLevel(logVo, AlarmBizConstant.ALARM_LEVEL_URGENT);

        AlarmLogVo voStatusConfirmedNo = cloneVoWithStatus(logVo, AlarmBizConstant.ALARM_CONFIRMED_GTY_NO);
        AlarmLogVo voStatusConfirmedYes = cloneVoWithStatus(logVo, AlarmBizConstant.ALARM_CONFIRMED_GTY_YES);
        AlarmLogVo voStatusCloseNo = cloneVoWithStatus(logVo, AlarmBizConstant.ALARM_CLOSE_NO);

        // 告警级别统计
        //告警级别:一般
        map.put("alarmLevelCommon", logService.getGTYCount(voLevelCommon));
        //告警级别:严重 2
        map.put("alarmLevelSerious", logService.getGTYCount(voLevelSerious));

        // 状态统计
        // 状态:待确认
        map.put("alarmConfirmedNo", logService.getGTYCount(voStatusConfirmedNo));
        // 状态:已确认(处理中)
        map.put("alarmConfirmedYes", logService.getGTYCount(voStatusConfirmedYes));
        // 状态:待关闭
        map.put("alarmCloseNo", logService.getGTYCount(voStatusCloseNo));

        return new R<>(map);
    }


    /**
     * 修改报警主表信息
     */
    @OperatorLog(operation = "修改报警主表记录", operatorType = OperatorType.SYSTEM)
    @PostMapping("/update")
    public R<Long> updateAlarmLog(@RequestBody AlarmLog alarmLog) {
        if (alarmLog == null || alarmLog.getAlarmLogId() == null) {
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("请求参数或主键ID不能为空！"));
        }
//        boolean updated = logService.updateById(alarmLog);

        boolean updated = logService.updateInfo(alarmLog);

        return updated ? new R<>(alarmLog.getAlarmLogId(), "更新成功") : new R<>(null,"更新失败");
    }

    @Autowired // NOSONAR
    private StringRedisTemplate redisTemplate;
    private static final String DATA_INTERRUPTION = "dataInterruption";
    /**
     * 查询数据是否中断
     */
    @GetMapping("/isInterrupted")
    public R<Boolean> isInterrupted() {

        Boolean result = false;
        String dataInterrupted = redisTemplate.opsForValue().get(DATA_INTERRUPTION);
        if(null != dataInterrupted){
            if("1".equals(dataInterrupted)){
                result = true;
            }
        }

        R<Boolean> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(result);
        return r;
    }

    private AlarmLogVo cloneVoWithLevel(AlarmLogVo original, String level) {
        AlarmLogVo copy = new AlarmLogVo();
        BeanUtils.copyProperties(original, copy);
        copy.setLevel(level);
        copy.setStatus(null);
        return copy;
    }

    private AlarmLogVo cloneVoWithStatus(AlarmLogVo original, String status) {
        AlarmLogVo copy = new AlarmLogVo();
        BeanUtils.copyProperties(original, copy);
        copy.setLevel(null);
        copy.setStatus(status);
        return copy;
    }

}
