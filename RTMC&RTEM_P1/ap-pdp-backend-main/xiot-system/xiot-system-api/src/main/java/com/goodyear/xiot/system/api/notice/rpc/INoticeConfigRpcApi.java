package com.goodyear.xiot.system.api.notice.rpc;

import com.goodyear.xiot.system.api.notice.config.MultiClientConfig;
import com.goodyear.xiot.system.api.service.hytrix.SystemRpcApiHystrix;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeConfigDto;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeGetConfigListDto;
import com.goodyear.xiot.system.api.notice.config.MultiClientConfig;
import com.goodyear.xiot.system.api.service.hytrix.SystemRpcApiHystrix;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;


@FeignClient(value = "xiot-system-srv", fallback = SystemRpcApiHystrix.class, configuration = MultiClientConfig.class, contextId = "system")
public interface INoticeConfigRpcApi {


    @PostMapping(value = "/rpc/config/list")
    R<Page<XiotNoticeConfigDto>> configList(@RequestParam("current") Long current, @RequestParam("size") Long size, @RequestBody XiotNoticeGetConfigListDto dto);


    @PostMapping("/rpc/config/add")
    public R<XiotNoticeConfigDto> addConfig(@RequestBody XiotNoticeConfigDto config);


    @PostMapping("/rpc/config/info/{id}")
    public R<XiotNoticeConfigDto> configInfo(@PathVariable("id") Long id);


    @PostMapping("/rpc/config/modify")
    public R<XiotNoticeConfigDto> modifyConfig(@RequestBody XiotNoticeConfigDto config);

    @PostMapping("/rpc/config/delete/{id}")
    public R<XiotNoticeConfigDto> deleteConfig(@PathVariable("id") Long id);


}
