package com.goodyear.xiot.system.srv.service;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.model.vo.XiotSystemLogListVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemLogVo;
import com.goodyear.xiot.system.srv.web.frontend.log.entity.OperationPanelLog;
import com.goodyear.xiot.system.srv.web.frontend.log.entity.XiotSystemLog;

import java.util.List;

/**
 * <p>
 * 操作功能区日志表  服务类
 * </p>
 *
 * @author goodyear
 * @since 2020-03-22
 */
public interface OperationPanelLogService extends IService<OperationPanelLog> {

    void addLog(OperationPanelLog panelLog);
}
