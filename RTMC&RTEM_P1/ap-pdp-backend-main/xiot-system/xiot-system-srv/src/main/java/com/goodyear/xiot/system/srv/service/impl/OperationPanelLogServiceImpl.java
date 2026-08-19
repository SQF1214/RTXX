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
import com.goodyear.xiot.system.srv.mapper.system.OperationPanelLogMapper;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemLogMapper;
import com.goodyear.xiot.system.srv.service.OperationPanelLogService;
import com.goodyear.xiot.system.srv.service.XiotSystemLogService;
import com.goodyear.xiot.system.srv.service.XiotSystemUserService;
import com.goodyear.xiot.system.srv.web.frontend.log.entity.OperationPanelLog;
import com.goodyear.xiot.system.srv.web.frontend.log.entity.XiotSystemLog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * <p>
 * 操作功能区日志表  服务实现类
 * </p>
 *
 * @author goodyear
 * @since 2020-03-22
 */
@Service
public class OperationPanelLogServiceImpl extends ServiceImpl<OperationPanelLogMapper, OperationPanelLog> implements OperationPanelLogService {

    @Autowired // NOSONAR
    XiotSystemUserService userService;
    @Autowired // NOSONAR
    OperationPanelLogMapper operationPanelLogMapper;



    @Override
    public void addLog(OperationPanelLog panelLog){
        panelLog.setCreateTime(LocalDateTime.now());//这里手动设置时间，防止时区问题
        if(null == panelLog.getUserId() && !StringUtil.isEmpty(panelLog.getUserName())){
            XiotSystemUser user = userService.getByUserNameFromAll(panelLog.getUserName());
            panelLog.setUserId(user.getUserId());
        }
        operationPanelLogMapper.insert(panelLog);
    }

}
