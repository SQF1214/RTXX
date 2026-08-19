package com.goodyear.xiot.system.srv.web.rpc.mail;

import javax.annotation.Resource;

import com.alibaba.fastjson.JSON;
import com.goodyear.xiot.system.srv.service.XiotNoticeSendLogService;
import com.goodyear.xiot.system.srv.web.frontend.notice.email.MailOauth2Service;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeSendLog;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class MailAsyncService {

    @Resource
    private JavaMailSender mailSender;
    @Resource
    private XiotNoticeSendLogService noticeSendLogService;
    @Resource
    MailOauth2Service mailOauth2Service;

    @Value("${spring.mail.username}")
    private String from;

    @Async("asyncExecutor")
    public void sendBatchAsync(List<String> receivers, String subject, String content, String businessKey) {

        Map<String,String> resultMap = new HashMap<>();
        for(String to : receivers){
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(from);
                message.setTo(to);
                message.setSubject(subject);
                message.setText(content);
                mailSender.send(message);
                log.info("【异步邮件发送成功】to={}", to);
                resultMap.put(to, "success");
            } catch (Exception e) {
                log.info("【异步邮件发送失败】to={}, msg={}", to, e.getMessage(), e);
                resultMap.put(to, e.getMessage());
            }
        }

        //发送记录
        XiotNoticeSendLog noticeSendLog = new XiotNoticeSendLog();
        noticeSendLog.setType("email");
        noticeSendLog.setReceiver(JSON.toJSONString(receivers));
        noticeSendLog.setContent(content);
        noticeSendLog.setResult(JSON.toJSONString(resultMap));
        if(null != businessKey){
            noticeSendLog.setBusinessKey(businessKey);
        }
        noticeSendLogService.save(noticeSendLog);
    }

//    @Async("asyncExecutor")
//    public void sendBatchAsync(List<String> receivers, String subject, String content, String businessKey) {
//
//        String result = mailOauth2Service.sendEmail(receivers, subject, content);
//
//        //发送记录
//        XiotNoticeSendLog noticeSendLog = new XiotNoticeSendLog();
//        noticeSendLog.setType("email");
//        noticeSendLog.setReceiver(JSON.toJSONString(receivers));
//        noticeSendLog.setContent(content);
//        noticeSendLog.setResult(result);
//        if(null != businessKey){
//            noticeSendLog.setBusinessKey(businessKey);
//        }
//        noticeSendLogService.save(noticeSendLog);
//    }
}
