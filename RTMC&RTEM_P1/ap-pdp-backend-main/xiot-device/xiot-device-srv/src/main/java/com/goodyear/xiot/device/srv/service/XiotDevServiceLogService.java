package com.goodyear.xiot.device.srv.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.com.protocal.message.service.ServiceCallMessage;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevSrvCallReplyDto;
import com.goodyear.xiot.device.srv.entity.XiotDevServiceLog;
import org.springframework.web.context.request.async.DeferredResult;

/**
 * <p>
 * 服务调用记录表 服务类
 * </p>
 *
 * @author 余卫青
 * @since 2022-03-04
 */
public interface XiotDevServiceLogService extends IService<XiotDevServiceLog> {


    boolean successRecord(XiotDevSrvCallReplyDto replyDto);

    boolean failRecord(ServiceCallMessage callMessage, String failResp);

    R<String> getFxStatus();

}
