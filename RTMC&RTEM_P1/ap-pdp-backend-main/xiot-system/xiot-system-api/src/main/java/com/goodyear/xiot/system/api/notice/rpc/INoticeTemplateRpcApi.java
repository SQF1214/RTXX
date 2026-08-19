package com.goodyear.xiot.system.api.notice.rpc;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.api.notice.config.MultiClientConfig;
import com.goodyear.xiot.system.api.service.hytrix.SystemRpcApiHystrix;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeGetTemplateListDto;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeTemplateDto;
import com.goodyear.xiot.system.api.notice.config.MultiClientConfig;
import com.goodyear.xiot.system.api.service.hytrix.SystemRpcApiHystrix;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;


@FeignClient(value = "xiot-system-srv", fallback = SystemRpcApiHystrix.class, configuration = MultiClientConfig.class, contextId = "system")
public interface INoticeTemplateRpcApi {


    @RequestMapping(value = "/rpc/template/list")
    public R<Page<XiotNoticeTemplateDto>> templateList(@RequestParam("current") Long current, @RequestParam("size") Long size, @RequestBody XiotNoticeGetTemplateListDto dto);


    @RequestMapping("/rpc/template/add")
    public R<XiotNoticeTemplateDto> addTemplate(@RequestBody XiotNoticeTemplateDto template);


    @RequestMapping("/rpc/template/info/{id}")
    public R<XiotNoticeTemplateDto> templateInfo(@PathVariable("id") Long id);


    @RequestMapping("/rpc/template/modify")
    public R<XiotNoticeTemplateDto> modifyTemplate(@RequestBody XiotNoticeTemplateDto template);

    @RequestMapping("/rpc/template/delete/{id}")
    public R<XiotNoticeTemplateDto> deleteTemplate(@PathVariable("id") Long id);

}
