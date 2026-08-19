package com.goodyear.xiot.alarm.srv.web.frontend;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.constant.AlarmErrorCodeEnum;
import com.goodyear.xiot.alarm.srv.entity.AlarmConfiguration;
import com.goodyear.xiot.alarm.srv.entity.AlarmNoticeConfiguration;
import com.goodyear.xiot.alarm.srv.entity.AlarmNoticeConfigurationDetails;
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
import java.util.Objects;

/**
 * <p>
 * 报警通知配置详情表 前端控制器
 * </p>
 */
@Transactional
@RestController
@RequestMapping(value = "/alarm/notice/configuration/details")
public class AlarmNoticeConfigurationDetailsController extends BaseController {
    
    @Resource
    AlarmNoticeConfigurationDetailsService alarmNoticeConfigurationDetailsService;

    /**
     * 添加报警通知配置详情
     * @param alarmNoticeConfigurationDetails
     * @return
     */
    @OperatorLog(operation = "添加报警通知配置详情", operatorType = OperatorType.ALARM_CONFIGURATION, isBusiness = true)
    @RequestMapping(value="/add",method=RequestMethod.POST)
    public R<AlarmNoticeConfigurationDetails> add(@Validated @RequestBody AlarmNoticeConfigurationDetails alarmNoticeConfigurationDetails){

        //校验同报警级别下时长为0的条数
        if(alarmNoticeConfigurationDetails.getNoticeConfigurationDetailsDuration() == 0){
            AlarmNoticeConfigurationDetails details = alarmNoticeConfigurationDetailsService.getOne(new LambdaQueryWrapper<AlarmNoticeConfigurationDetails>()
                    .eq(AlarmNoticeConfigurationDetails::getNoticeConfigurationDetailsDuration, 0)
                    .eq(AlarmNoticeConfigurationDetails::getNoticeConfigurationId, alarmNoticeConfigurationDetails.getNoticeConfigurationId())
                    .eq(AlarmNoticeConfigurationDetails::getNoticeConfigurationDetailsLevel, alarmNoticeConfigurationDetails.getNoticeConfigurationDetailsLevel())
            );
            if(null!=details){
                throw new BusinessException(AlarmErrorCodeEnum.SYS_DATA_ERR.setMsg("同报警级别下，时长为0最多配置一项"));
            }
        }

        LocalDateTime now = LocalDateTime.now();
        alarmNoticeConfigurationDetails.setUpdateTime(now);
        alarmNoticeConfigurationDetails.setCreateTime(now);
        alarmNoticeConfigurationDetailsService.save(alarmNoticeConfigurationDetails);
        
        R<AlarmNoticeConfigurationDetails> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(alarmNoticeConfigurationDetails);
        return r;
    }

    /**
     * 更新报警通知配置详情
     * @param alarmNoticeConfigurationDetails
     * @return
     */
    @OperatorLog(operation = "更新报警通知配置详情", operatorType = OperatorType.ALARM_CONFIGURATION, isBusiness = true)
    @RequestMapping(value="/update",method=RequestMethod.POST)
    public R<AlarmNoticeConfigurationDetails> update(@Validated @RequestBody AlarmNoticeConfigurationDetails alarmNoticeConfigurationDetails){

        //校验同报警级别下时长为0的条数
        if(alarmNoticeConfigurationDetails.getNoticeConfigurationDetailsDuration() == 0){
            AlarmNoticeConfigurationDetails details = alarmNoticeConfigurationDetailsService.getOne(new LambdaQueryWrapper<AlarmNoticeConfigurationDetails>()
                    .eq(AlarmNoticeConfigurationDetails::getNoticeConfigurationDetailsDuration, 0)
                    .eq(AlarmNoticeConfigurationDetails::getNoticeConfigurationId, alarmNoticeConfigurationDetails.getNoticeConfigurationId())
                    .eq(AlarmNoticeConfigurationDetails::getNoticeConfigurationDetailsLevel, alarmNoticeConfigurationDetails.getNoticeConfigurationDetailsLevel())
            );
            if(null!=details && !Objects.equals(details.getNoticeConfigurationDetailsId(), alarmNoticeConfigurationDetails.getNoticeConfigurationDetailsId())){
                throw new BusinessException(AlarmErrorCodeEnum.SYS_DATA_ERR.setMsg("同报警级别下，时长为0最多配置一项"));
            }
        }

        alarmNoticeConfigurationDetails.setUpdateTime(LocalDateTime.now());
        alarmNoticeConfigurationDetailsService.updateById(alarmNoticeConfigurationDetails);

        R<AlarmNoticeConfigurationDetails> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(alarmNoticeConfigurationDetails);
        return r;
    }

    /**
     * 删除报警通知配置详情
     * @param noticeConfigurationDetailsId
     * @return
     */
    @OperatorLog(operation = "删除报警通知配置详情", operatorType = OperatorType.ALARM_CONFIGURATION, isBusiness = true)
    @RequestMapping(value="/delete",method=RequestMethod.POST)
    public R delete(@RequestParam("noticeConfigurationDetailsId") Long noticeConfigurationDetailsId){

        alarmNoticeConfigurationDetailsService.removeById(noticeConfigurationDetailsId);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }


    /**
     * 获取报警通知配置详情列表
     * @param current
     * @param size
     * @return
     */
    @RequestMapping(value="/page",method=RequestMethod.POST)
    public R<Page<AlarmNoticeConfigurationDetails>> page(@RequestParam(value = "noticeConfigurationId") Long noticeConfigurationId,
                                                         @RequestParam(value = "current", defaultValue = "0") Long current,
                                                         @RequestParam(value = "size", defaultValue = "10") Long size,
                                                         @RequestParam(value = "search", required = false) String search){

        Page<AlarmNoticeConfigurationDetails> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);

        LambdaQueryWrapper<AlarmNoticeConfigurationDetails> queryWrapper = new QueryWrapper<AlarmNoticeConfigurationDetails>().lambda();
        queryWrapper.eq(AlarmNoticeConfigurationDetails::getNoticeConfigurationId, noticeConfigurationId);

        if(null != search && !search.isEmpty()){
            queryWrapper.and(qw->qw
                    .like(AlarmNoticeConfigurationDetails::getNoticeConfigurationDetailsName, search)
            );
        }

        alarmNoticeConfigurationDetailsService.page(page, queryWrapper);

        R<Page<AlarmNoticeConfigurationDetails>> result = new R<>();
        result.setCode(R.SUCCESS);
        result.setData(page);
        return result;
    }
}