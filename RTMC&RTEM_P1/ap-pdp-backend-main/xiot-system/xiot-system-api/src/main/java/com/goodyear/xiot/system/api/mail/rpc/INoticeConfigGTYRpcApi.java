package com.goodyear.xiot.system.api.mail.rpc;

import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.notice.config.MultiClientConfig;
import com.goodyear.xiot.system.api.service.hytrix.SystemRpcApiHystrix;
import com.goodyear.xiot.base.dto.AlarmInfo;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.notice.config.MultiClientConfig;
import com.goodyear.xiot.system.api.service.hytrix.SystemRpcApiHystrix;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * @author TT
 */
@FeignClient(
        value = "xiot-system-srv",
        fallback = SystemRpcApiHystrix.class,
        configuration = MultiClientConfig.class,
        contextId = "system"
)
public interface INoticeConfigGTYRpcApi {

    @PostMapping("/rpc/mail/sendSimpleByRole")
    R<String> sendSimpleByRole(@RequestParam("role") String role,
                               @RequestParam("subject") String subject,
                               @RequestParam("content") String content);

    @PostMapping("/rpc/mail/sendEmailByBusinessTypeAndRole")
    R<String> sendEmailByBusinessTypeAndRole(@RequestParam("businessType") String businessType,
                                             @RequestParam("roleList") List<String> roleList,
                                             @RequestParam("businessKey") String businessKey,
                                             @RequestParam("includeHistoricalReceivers") Boolean includeHistoricalReceivers,
                                             @RequestParam("subject") String subject,
                                             @RequestParam("template") String templateName,
                                             @RequestBody AlarmInfo alarmInfo);
}