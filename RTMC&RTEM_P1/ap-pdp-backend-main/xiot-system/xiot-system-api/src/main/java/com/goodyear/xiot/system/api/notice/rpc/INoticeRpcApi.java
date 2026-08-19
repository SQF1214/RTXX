package com.goodyear.xiot.system.api.notice.rpc;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.goodyear.xiot.system.api.model.dto.notice.*;
import com.goodyear.xiot.system.api.notice.config.MultiClientConfig;
import com.goodyear.xiot.system.api.service.hytrix.SystemRpcApiHystrix;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.notice.config.MultiClientConfig;
import com.goodyear.xiot.system.api.service.hytrix.SystemRpcApiHystrix;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import javax.validation.constraints.NotNull;
import java.util.List;


@FeignClient(value = "xiot-system-srv", fallback = SystemRpcApiHystrix.class, configuration = MultiClientConfig.class, contextId = "system")
public interface INoticeRpcApi {


    @PostMapping(value = "/rpc/notice/send")
    R<String> sendNotice(@NotNull @RequestBody XiotSendNoticeDto dto);

    @PostMapping(value = "/rpc/sms/sendmessage")
    R<String> sendMessage(@NotNull @RequestBody XiotSmsSendDto dto);

    @PostMapping(value = "/rpc/email/send")
    R<String> sendEmail(@NotNull @RequestBody XiotEmailSendDto dto);


    @PostMapping(value = "/rpc/sms/send/log")
    R<IPage<XiotNoticeSendLogDto>> getNoticeSendLog(@RequestParam(value = "current") Long current,
                                                    @RequestParam(value = "size") Long size,
                                                    @RequestParam(value = "type",required = false) String noticeType,
                                                    @RequestParam(value = "startTime", required = false) String startTime,
                                                    @RequestParam(value = "endTime", required = false) String endTime);

    @Deprecated
    @PostMapping(value = "/rpc/sms/template")
    R<List<XiotSmsTemplateDto>> getSmsTemplate();


}
