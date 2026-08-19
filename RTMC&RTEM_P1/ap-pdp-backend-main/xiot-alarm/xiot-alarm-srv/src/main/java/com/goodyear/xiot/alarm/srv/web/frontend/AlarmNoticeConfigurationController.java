package com.goodyear.xiot.alarm.srv.web.frontend;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.constant.AlarmErrorCodeEnum;
import com.goodyear.xiot.alarm.srv.entity.*;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationService;
import com.goodyear.xiot.alarm.srv.service.AlarmNoticeConfigurationDetailsService;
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
import java.util.List;

/**
 * <p>
 * 报警通知配置表 前端控制器
 * </p>
 */
@Transactional
@RestController
@RequestMapping(value = "/alarm/notice/configuration")
public class AlarmNoticeConfigurationController extends BaseController {
    
    @Resource
    AlarmNoticeConfigurationService alarmNoticeConfigurationService;
    @Resource
    AlarmNoticeConfigurationDetailsService alarmNoticeConfigurationDetailsService;
    @Resource
    AlarmConfigurationService alarmConfigurationService;

    /**
     * 添加报警通知配置
     * @param alarmNoticeConfiguration
     * @return
     */
    @OperatorLog(operation = "添加报警通知配置", operatorType = OperatorType.ALARM_CONFIGURATION, isBusiness = true)
    @RequestMapping(value="/add",method=RequestMethod.POST)
    public R<AlarmNoticeConfiguration> add(@Validated @RequestBody AlarmNoticeConfiguration alarmNoticeConfiguration){

        LocalDateTime now = LocalDateTime.now();
        alarmNoticeConfiguration.setUpdateTime(now);
        alarmNoticeConfiguration.setCreateTime(now);
        alarmNoticeConfigurationService.save(alarmNoticeConfiguration);
        
        R<AlarmNoticeConfiguration> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(alarmNoticeConfiguration);
        return r;
    }

    /**
     * 更新报警通知配置
     * @param alarmNoticeConfiguration
     * @return
     */
    @OperatorLog(operation = "更新报警通知配置", operatorType = OperatorType.ALARM_CONFIGURATION, isBusiness = true)
    @RequestMapping(value="/update",method=RequestMethod.POST)
    public R<AlarmNoticeConfiguration> update(@Validated @RequestBody AlarmNoticeConfiguration alarmNoticeConfiguration){

        alarmNoticeConfiguration.setUpdateTime(LocalDateTime.now());
        alarmNoticeConfigurationService.updateById(alarmNoticeConfiguration);

        R<AlarmNoticeConfiguration> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(alarmNoticeConfiguration);
        return r;
    }

    /**
     * 删除报警通知配置
     * @param noticeConfigurationId
     * @return
     */
    @OperatorLog(operation = "删除报警通知配置", operatorType = OperatorType.ALARM_CONFIGURATION, isBusiness = true)
    @RequestMapping(value="/delete",method=RequestMethod.POST)
    public R delete(@RequestParam("noticeConfigurationId") Long noticeConfigurationId){

        //校验报警配置中是否已使用该通知配置
        List<AlarmConfiguration> alarmConfigurationList = alarmConfigurationService.list(new LambdaQueryWrapper<AlarmConfiguration>()
                .eq(AlarmConfiguration::getNoticeConfigurationId, noticeConfigurationId));
        if(null!=alarmConfigurationList && alarmConfigurationList.size()>0){
            StringBuilder s = new StringBuilder("[");
            for(int i=0; i<alarmConfigurationList.size(); i++){
                if(i==0){
                    s.append(alarmConfigurationList.get(i).getName());
                }else {
                    s.append(",").append(alarmConfigurationList.get(i).getName());
                }
            }
            s.append("]");

            throw new BusinessException(AlarmErrorCodeEnum.SYS_DATA_ERR.setMsg("该报警通知配置正在被使用，请修改以下报警配置后再尝试:" + s));
        }

        alarmNoticeConfigurationDetailsService.remove(new LambdaQueryWrapper<AlarmNoticeConfigurationDetails>()
                .eq(AlarmNoticeConfigurationDetails::getNoticeConfigurationId, noticeConfigurationId));
        alarmNoticeConfigurationService.removeById(noticeConfigurationId);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }


    /**
     * 获取报警通知配置列表
     * @param current
     * @param size
     * @return
     */
    @RequestMapping(value="/page",method=RequestMethod.POST)
    public R<Page<AlarmNoticeConfiguration>> page(@RequestParam(value = "noticeConfigurationType", required = false) String noticeConfigurationType,
                                                  @RequestParam(value = "current", defaultValue = "0") Long current,
                                                  @RequestParam(value = "size", defaultValue = "10") Long size,
                                                  @RequestParam(value = "search", required = false) String search){

        Page<AlarmNoticeConfiguration> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);

        LambdaQueryWrapper<AlarmNoticeConfiguration> queryWrapper = new QueryWrapper<AlarmNoticeConfiguration>().lambda();

        if(null!=noticeConfigurationType && !noticeConfigurationType.isEmpty()){
            queryWrapper.eq(AlarmNoticeConfiguration::getNoticeConfigurationType, noticeConfigurationType);
        }

        if(null != search && !search.isEmpty()){
            queryWrapper.and(qw->qw
                    .like(AlarmNoticeConfiguration::getNoticeConfigurationName, search)
                    .or()
                    .like(AlarmNoticeConfiguration::getNoticeConfigurationDescription, search));
        }

        alarmNoticeConfigurationService.page(page, queryWrapper);

        R<Page<AlarmNoticeConfiguration>> result = new R<>();
        result.setCode(R.SUCCESS);
        result.setData(page);
        return result;
    }
}