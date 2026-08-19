package com.goodyear.xiot.system.api.log.rpc;

import com.goodyear.xiot.system.api.model.dto.log.XiotSystemLogDto;
import com.goodyear.xiot.system.api.notice.config.MultiClientConfig;
import com.goodyear.xiot.system.api.service.hytrix.SystemRpcApiHystrix;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.model.dto.log.XiotSystemLogDto;
import com.goodyear.xiot.system.api.notice.config.MultiClientConfig;
import com.goodyear.xiot.system.api.service.hytrix.SystemRpcApiHystrix;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@FeignClient(value = "xiot-system-srv", fallback = SystemRpcApiHystrix.class, configuration = MultiClientConfig.class, contextId = "system")
public interface ISystemLogRpcApi {
    @RequestMapping(value = "/rpc/system/log/add")
    R addLog(@RequestBody XiotSystemLogDto systemLogDto);

}
