package com.goodyear.xiot.system.srv.service;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.model.vo.XiotSystemLogListVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemLogVo;
import com.goodyear.xiot.system.srv.web.frontend.log.entity.XiotSystemLog;


import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 日志表  服务类
 * </p>
 *
 * @author goodyear
 * @since 2020-03-22
 */
public interface XiotSystemLogService extends IService<XiotSystemLog> {

    R<Page<XiotSystemLogVo>> getVoListByPage(Page checkPage, XiotSystemLogListVo vo);
    Page<XiotSystemLog> getPage(Page<XiotSystemLog> page, LocalDateTime startTime, LocalDateTime endTime,
                                Integer source, Boolean isBusiness, String businessType, String keyword);

    List<XiotSystemLog> getListByIds(List<Long> ids);

    void addLog(XiotSystemLog systemLog);
    void delLogTask();
}
