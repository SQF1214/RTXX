package com.goodyear.xiot.system.srv.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.base.utils.StringUtil;
import com.goodyear.xiot.system.api.model.vo.XiotSystemLogListVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemLogVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemUser;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemLogMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemLogService;
import com.goodyear.xiot.system.srv.service.XiotSystemUserService;
import com.goodyear.xiot.system.srv.web.frontend.log.entity.XiotSystemLog;
import org.apache.ibatis.annotations.Param;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * <p>
 * 日志表  服务实现类
 * </p>
 *
 * @author goodyear
 * @since 2020-03-22
 */
@Service
public class XiotSystemLogServiceImpl extends ServiceImpl<XiotSystemLogMapper, XiotSystemLog> implements XiotSystemLogService {

    @Autowired // NOSONAR
    XiotSystemUserService userService;
    @Autowired // NOSONAR
    XiotSystemLogMapper systemLogMapper;

    @Override
    public R<Page<XiotSystemLogVo>> getVoListByPage(Page pageParam, XiotSystemLogListVo vo) {
        QueryWrapper<XiotSystemLog> queryWrapper=new QueryWrapper();
        DateTimeFormatter formatter = DateTimeFormatter.ISO_DATE_TIME;
        if (vo.getStartDate()!=null){
            vo.setStartDate(LocalDateTime.parse(vo.getStartDate().toString(), formatter));
            queryWrapper.lambda().ge(XiotSystemLog::getCreateTime,vo.getStartDate());
        }
        if (vo.getEndDate()!=null){
            vo.setEndDate(LocalDateTime.parse(vo.getEndDate().toString(), formatter));
            queryWrapper.lambda().le(XiotSystemLog::getCreateTime,vo.getEndDate());
        }
        if(vo.getSource()!=null){
            queryWrapper.lambda().eq(XiotSystemLog::getSource,vo.getSource());
        }
        if(vo.getUserId()!=null){
            queryWrapper.lambda().eq(XiotSystemLog::getUserId,vo.getUserId());
        }
        if(vo.getProd_id()!=null){
            queryWrapper.lambda().eq(XiotSystemLog::getProd_id,vo.getProd_id());
        }
        if(vo.getDevice_id()!=null){
            queryWrapper.lambda().eq(XiotSystemLog::getDevice_id,vo.getDevice_id());
        }
        if(vo.getLog_type()!=null){
            queryWrapper.lambda().eq(XiotSystemLog::getLog_type,vo.getLog_type());
        }
        if(vo.getKeyword()!=null){
            queryWrapper.lambda().and(qw->qw.like(XiotSystemLog::getIp,vo.getKeyword()).
                    or().like(XiotSystemLog::getMethod,vo.getKeyword()).
                    or().like(XiotSystemLog::getRequest_user,vo.getKeyword()));
        }
        queryWrapper.lambda().orderByDesc(XiotSystemLog::getCreateTime);

        Page page =this.page(pageParam,queryWrapper);
        Page voPage=new Page();
        BeanCopyUtil.copyProperties(page,voPage);
        List<XiotSystemLog> records=page.getRecords();
        List<XiotSystemLogVo> voRecords= BeanCopyUtil.copyListProperties(records, XiotSystemLogVo::new);
        voPage.setRecords(voRecords);
        R<Page<XiotSystemLogVo>> r = new R<>();
        r.setData(voPage);
        r.setCode(R.SUCCESS);
        return r;

    }

    @Override
    public Page<XiotSystemLog> getPage(Page<XiotSystemLog> page, LocalDateTime startTime, LocalDateTime endTime,
                                       Integer source, Boolean isBusiness, String businessType, String keyword){
        return systemLogMapper.getPage(page, startTime, endTime, source, isBusiness, businessType, keyword);
    }

    @Override
    public List<XiotSystemLog> getListByIds(List<Long> ids) {
        QueryWrapper<XiotSystemLog> queryWrapper=new QueryWrapper<XiotSystemLog>();
        queryWrapper.lambda().in(XiotSystemLog::getId,ids);
        return this.list(queryWrapper);
    }

    @Override
    public void addLog(XiotSystemLog systemLog) {
        systemLog.setCreateTime(LocalDateTime.now());//这里手动设置时间，防止时区问题
        if(null == systemLog.getTenantId() && !StringUtil.isEmpty(systemLog.getUsername())){
            XiotSystemUser user = userService.getByUserNameFromAll(systemLog.getUsername());
            systemLog.setTenantId(user.getTenantId())
                    .setUserId(user.getUserId());
        }

        this.save(systemLog);
    }

    @Override
    public void delLogTask() {
        LocalDateTime now = LocalDateTime.now();

        LocalDateTime ninetyDaysBefore = now.minusDays(90);

        QueryWrapper<XiotSystemLog> queryWrapper = new QueryWrapper<>();
        queryWrapper.lt("create_Time", ninetyDaysBefore);

        systemLogMapper.delete(queryWrapper);
    }
}
