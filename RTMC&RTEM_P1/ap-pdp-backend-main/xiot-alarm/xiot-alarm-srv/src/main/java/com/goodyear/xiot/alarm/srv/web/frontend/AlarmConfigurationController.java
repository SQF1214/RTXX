package com.goodyear.xiot.alarm.srv.web.frontend;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.constant.AlarmErrorCodeEnum;
import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.entity.*;
import com.goodyear.xiot.alarm.srv.mapper.AlarmControlMapper;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import com.goodyear.xiot.alarm.srv.service.AlarmNoticeConfigurationService;
import com.goodyear.xiot.base.controller.BaseController;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.*;

/**
 * <p>
 * 报警配置表 前端控制器
 * </p>
 */
@Transactional
@RestController
@RequestMapping(value = "/alarm/configuration")
public class AlarmConfigurationController extends BaseController {
    
    @Resource
    AlarmConfigurationService alarmConfigurationService;
    @Resource
    AlarmConfigurationDetailsService alarmConfigurationDetailsService;
    @Resource
    AlarmLogService alarmLogService;
    @Resource
    DevRpcClient devRpcClient;
    @Resource
    AlarmControlMapper alarmControlMapper;
    @Resource
    AlarmNoticeConfigurationService alarmNoticeConfigurationService;

    /**
     * 添加报警配置
     * @param alarmConfiguration
     * @return
     */
    @OperatorLog(operation = "添加报警配置", operatorType = OperatorType.ALARM_CONFIGURATION, isBusiness = true)
    @RequestMapping(value="/add",method=RequestMethod.POST)
    public R<AlarmConfiguration> add(@Validated @RequestBody AlarmConfiguration alarmConfiguration){

        alarmConfigurationService.save(alarmConfiguration);
        for(AlarmConfigurationDetails alarmConfigurationDetails : alarmConfiguration.getAlarmConfigurationDetailsList()){
            alarmConfigurationDetails.setAlarmConId(alarmConfiguration.getAlarmConId());
        }
        alarmConfigurationDetailsService.saveBatch(alarmConfiguration.getAlarmConfigurationDetailsList());
        
        R<AlarmConfiguration> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(alarmConfiguration);
        return r;
    }

    /**
     * 更新报警配置
     * @param alarmConfiguration
     * @return
     */
    @OperatorLog(operation = "更新报警配置", operatorType = OperatorType.ALARM_CONFIGURATION, isBusiness = true)
    @RequestMapping(value="/update",method=RequestMethod.POST)
    public R<AlarmConfiguration> update(@Validated @RequestBody AlarmConfiguration alarmConfiguration){

        alarmConfigurationService.updateById(alarmConfiguration);
        alarmConfigurationDetailsService.remove(new LambdaQueryWrapper<AlarmConfigurationDetails>()
                .eq(AlarmConfigurationDetails::getAlarmConId, alarmConfiguration.getAlarmConId()));
        for(AlarmConfigurationDetails alarmConfigurationDetails : alarmConfiguration.getAlarmConfigurationDetailsList()){
            alarmConfigurationDetails.setAlarmConId(alarmConfiguration.getAlarmConId());
        }
        alarmConfigurationDetailsService.saveBatch(alarmConfiguration.getAlarmConfigurationDetailsList());

        R<AlarmConfiguration> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(alarmConfiguration);
        return r;
    }

    /**
     * 设置报警配置状态
     * @param alarmConId
     * @param isEnabled
     * @return
     */
    @OperatorLog(operation = "设置报警配置状态", operatorType = OperatorType.ALARM_CONFIGURATION, isBusiness = true)
    @RequestMapping(value="/setStatus",method=RequestMethod.POST)
    public R status(@RequestParam("alarmConId") Long alarmConId, @RequestParam("isEnabled") Boolean isEnabled){

        alarmConfigurationService.update(new LambdaUpdateWrapper<AlarmConfiguration>()
                .set(AlarmConfiguration::getIsEnabled, isEnabled).in(AlarmConfiguration::getAlarmConId, alarmConId));

        R r = new R<>();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 删除报警配置
     * @param alarmConId
     * @return
     */
    @OperatorLog(operation = "删除报警配置", operatorType = OperatorType.ALARM_CONFIGURATION, isBusiness = true)
    @RequestMapping(value="/delete",method=RequestMethod.POST)
    public R delete(@RequestParam("alarmConId") Long alarmConId){

        if(alarmLogService.count(new LambdaQueryWrapper<AlarmLog>().eq(AlarmLog::getAlarmConId, alarmConId)) > 0){
            throw new BusinessException(AlarmErrorCodeEnum.SYS_DATA_ERR.setMsg("该报警配置已产生报警记录，无法删除"));
        }

        alarmConfigurationDetailsService.remove(new LambdaQueryWrapper<AlarmConfigurationDetails>()
                .eq(AlarmConfigurationDetails::getAlarmConId, alarmConId));
        alarmConfigurationService.removeById(alarmConId);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 获取报警配置详情
     * @param alarmConId
     * @return
     */
    @RequestMapping(value="/detail",method=RequestMethod.POST)
    public R<AlarmConfiguration> detail(@RequestParam("alarmConId") Long alarmConId){

        AlarmConfiguration alarmConfiguration = alarmConfigurationService.getById(alarmConId);

        if(null != alarmConfiguration.getNoticeConfigurationId()){
            AlarmNoticeConfiguration alarmNoticeConfiguration = alarmNoticeConfigurationService.getById(alarmConfiguration.getNoticeConfigurationId());
            alarmConfiguration.setNoticeConfigurationName(alarmNoticeConfiguration.getNoticeConfigurationName());
        }

        List<AlarmConfigurationDetails> alarmConfigurationDetailsList = alarmConfigurationDetailsService.list(
                new LambdaQueryWrapper<AlarmConfigurationDetails>().eq(AlarmConfigurationDetails::getAlarmConId, alarmConId)
        );
        alarmConfiguration.setAlarmConfigurationDetailsList(alarmConfigurationDetailsList);

        R<AlarmConfiguration> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(alarmConfiguration);
        return r;
    }


    /**
     * 获取报警配置列表
     * @param type
     * @param current
     * @param size
     * @return
     */
    @RequestMapping(value="/page",method=RequestMethod.POST)
    public R<Page<AlarmConfiguration>> page(@RequestParam("type") String type,
                                            @RequestParam(value = "current", defaultValue = "0") Long current,
                                            @RequestParam(value = "size", defaultValue = "10") Long size,
                                            @RequestParam(value = "search", required = false) String search){

        Page<AlarmConfiguration> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);

        LambdaQueryWrapper<AlarmConfiguration> queryWrapper = new QueryWrapper<AlarmConfiguration>().lambda();
        queryWrapper.eq(AlarmConfiguration::getType, type);

        if(null != search && !search.isEmpty()){
            queryWrapper.and(qw->qw
                    .like(AlarmConfiguration::getName, search)
                    .or()
                    .like(AlarmConfiguration::getDescription, search)
                    .or()
                    .like(AlarmConfiguration::getSubPartId, search));
        }

        alarmConfigurationService.page(page, queryWrapper);

        R<Page<AlarmConfiguration>> result = new R<>();
        result.setCode(R.SUCCESS);
        result.setData(page);
        return result;
    }

    /**
     * 获取停机模式信息
     * @param equipmentName
     * @return
     */
    @GetMapping("/getAlarmControl")
    public R<AlarmControl> getAlarmControl(@RequestParam("equipmentName") String equipmentName){
        AlarmControl alarmControl = alarmControlMapper.selectOne(new LambdaQueryWrapper<AlarmControl>()
                .eq(AlarmControl::getEquipmentName, equipmentName));
        R<AlarmControl> result = new R<>();
        result.setCode(R.SUCCESS);
        result.setData(alarmControl);
        return result;
    }

    /**
     * 修改停机模式信息
     * @param alarmControl
     * @return
     */
    @OperatorLog(operation = "切换停机模式", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @PostMapping("/updateAlarmControl")
    public R<AlarmControl> updateAlarmControl(@RequestBody AlarmControl alarmControl){

        if(alarmControl.getStatus()){
            alarmControl.setLastTrueTime(LocalDateTime.now());
        }else{
            alarmControl.setLastFalseTime(LocalDateTime.now());
        }

        if(null != alarmControl.getId()){
            alarmControlMapper.updateById(alarmControl);
        }else{
            alarmControlMapper.insert(alarmControl);
        }

        R<AlarmControl> result = new R<>();
        result.setCode(R.SUCCESS);
        result.setData(alarmControl);
        return result;
    }
}