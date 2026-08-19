package com.goodyear.xiot.system.srv.web.rpc.log;

import com.goodyear.xiot.system.srv.service.XiotSystemLogService;
import com.goodyear.xiot.system.srv.web.frontend.log.entity.XiotSystemLog;
import com.goodyear.xiot.base.controller.BaseClient;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.system.api.log.rpc.ISystemLogRpcApi;
import com.goodyear.xiot.system.api.model.dto.log.XiotSystemLogDto;
import com.goodyear.xiot.system.srv.service.XiotSystemLogService;
import com.goodyear.xiot.system.srv.web.frontend.log.entity.XiotSystemLog;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
public class SystemLogRpcFeignClient extends BaseClient implements ISystemLogRpcApi {

    @Autowired // NOSONAR
    private XiotSystemLogService logService;

    @Override
    public R addLog(XiotSystemLogDto systemLogDto) {

        XiotSystemLog systemLog = new XiotSystemLog();
        BeanCopyUtil.copyProperties(systemLogDto, systemLog);
        logService.addLog(systemLog);

        R r = new R<>();
        r.setCode(R.SUCCESS);
        return r;
    }
}
