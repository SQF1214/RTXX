package com.goodyear.xiot.system.srv.web.frontend.notice.util;

import com.sun.mail.smtp.SMTPAddressFailedException;
import com.sun.mail.util.MailConnectException;
import com.goodyear.xiot.base.constant.XiotConstant;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.exception.ErrorCodeEnum;
import com.goodyear.xiot.system.api.model.dto.notice.XiotEmailSendDto;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeLogDto;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeSendLog;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import javax.mail.internet.MimeMessage;
import java.util.Properties;

@Service
@Slf4j
public class EmailUtil {
    public static XiotNoticeLogDto sendEmail(XiotEmailSendDto emailSendDto) {
        XiotNoticeLogDto xiotNoticeLogDto = new XiotNoticeLogDto();
        try {
            xiotNoticeLogDto.setContent(emailSendDto.getContent());
            xiotNoticeLogDto.setReceiver(emailSendDto.getRecipient());
            xiotNoticeLogDto.setParam(emailSendDto.getEmileTitle());
            xiotNoticeLogDto.setType(XiotConstant.DICT_VALUE_NOTICE_TYPE_EMAIL);

            JavaMailSenderImpl sender = new JavaMailSenderImpl();
            sender.setHost(emailSendDto.getServerAddress());
            sender.setPort(emailSendDto.getPort());
            sender.setUsername(emailSendDto.getUsername());
            sender.setPassword(emailSendDto.getPassword());
            sender.setProtocol("smtps");
            Properties p = new Properties();
            p.setProperty("mail.smtp.starttls.enable", "true");
            p.setProperty("mail.smtp.starttls.required", "true");
            //p.setProperty("mail.smtp.ssl.enable", "true");
            sender.setJavaMailProperties(p);
            MimeMessage mimeMessage = sender.createMimeMessage();
            MimeMessageHelper messageHelper = null;
            messageHelper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            messageHelper.setFrom(emailSendDto.getSender());
            messageHelper.setTo(emailSendDto.getRecipient().split(","));
            messageHelper.setSubject(emailSendDto.getEmileTitle());
            messageHelper.setText(emailSendDto.getContent(), true);

            sender.send(mimeMessage);
            xiotNoticeLogDto.setResult("发送成功");
        } catch (MailConnectException e){
            xiotNoticeLogDto.setResult("错误的端口或主机");
            xiotNoticeLogDto.setException( new BusinessException(ErrorCodeEnum.EMAIL_SEND_ERROR_WRONG_HOST_OR_PORT));
        }
        catch (SMTPAddressFailedException e){
            xiotNoticeLogDto.setResult("错误的收件人地址或收件人现在无法收到邮件");
            xiotNoticeLogDto.setException( new BusinessException(ErrorCodeEnum.EMAIL_SEND_ERROR_WRONG_ADDR));
        } catch (MailAuthenticationException e){
            xiotNoticeLogDto.setResult("邮箱身份认证失败");
            xiotNoticeLogDto.setException(new BusinessException(ErrorCodeEnum.EMAIL_SEND_ERROR_AUTH_ERROR));
        }
        catch (Exception e) {
            log.error("邮件发送失败: {}", e.getMessage());
            xiotNoticeLogDto.setResult(e.getMessage());
            xiotNoticeLogDto.setException( new BusinessException(ErrorCodeEnum.EMAIL_SEND_ERROR));

        }
        return xiotNoticeLogDto;
    }


//    /**
//     * 简单文本邮件
//     * @param to 收件人
//     * @param subject 主题
//     * @param content 内容
//     */
//    public void sendSimpleMail(String to, String subject, String content) {
//
//       // createSender();
//
//        //创建SimpleMailMessage对象
//        SimpleMailMessage message = new SimpleMailMessage();
//        //邮件发送人
//        message.setFrom(address);
//        //邮件接收人
//        message.setTo(to);
//        //邮件主题
//        message.setSubject(subject);
//        //邮件内容
//        message.setText(content);
//        //发送邮件
//        try {
//            sender.send(message);
//        }catch (Exception e){
////            
//            throw new BusinessException(ErrorCodeEnum.EMAIL_SEND_ERROR);
//        }
//    }
}
