package com.goodyear.xiot.system.srv.web.frontend.notice.util;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.dysmsapi.model.v20170525.SendSmsRequest;
import com.aliyuncs.dysmsapi.model.v20170525.SendSmsResponse;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.profile.DefaultProfile;
import com.goodyear.xiot.base.constant.XiotConstant;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.exception.ErrorCodeEnum;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeLogDto;
import com.goodyear.xiot.system.api.model.dto.notice.XiotSmsSendDto;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SmsUtil {

    public static XiotNoticeLogDto sendSmsMessage(XiotSmsSendDto smsSendDto) {
        System.setProperty("sun.net.client.defaultConnectTimeout", "10000");
        System.setProperty("sun.net.client.defaultReadTimeout", "10000");
        XiotNoticeLogDto xiotNoticeLogDto = new XiotNoticeLogDto();
        try {
            xiotNoticeLogDto.setType(XiotConstant.DICT_VALUE_NOTICE_TYPE_SMS);
            xiotNoticeLogDto.setParam(smsSendDto.getTemplateParam());
            xiotNoticeLogDto.setReceiver(smsSendDto.getRecipient());
            xiotNoticeLogDto.setContent(smsSendDto.getContent());

            DefaultProfile profile = DefaultProfile.getProfile(smsSendDto.getRegionId(), smsSendDto.getAccesskeyId(), smsSendDto.getPassword());
            DefaultProfile.addEndpoint(smsSendDto.getRegionId(), smsSendDto.getRegionId(), "Dysmsapi", "dysmsapi.aliyuncs.com");
            IAcsClient acsClient = new DefaultAcsClient(profile);
            SendSmsRequest request = new SendSmsRequest();
            request.setPhoneNumbers(smsSendDto.getRecipient());
            request.setSignName(smsSendDto.getSmsSignature());
            request.setTemplateCode(smsSendDto.getSmsTemplateCode());
            request.setTemplateParam(smsSendDto.getTemplateParam());

            log.info("向短信分平台发送数据：signName:xiot,phoneNumber:" +
                    smsSendDto.getRecipient() + ",tmpCode:"+smsSendDto.getSmsTemplateCode()+",templateParam:"+smsSendDto.getTemplateParam());
            SendSmsResponse sendSmsResponse = acsClient.getAcsResponse(request);
            log.info("短信分平台返回数据：" + JSON.toJSONString(sendSmsResponse, SerializerFeature.WriteMapNullValue));

            acsClient.shutdown();

            if(null == sendSmsResponse){
                xiotNoticeLogDto.setException( new BusinessException(ErrorCodeEnum.SMS_SEND_FAILED));
                xiotNoticeLogDto.setResult(ErrorCodeEnum.EMAIL_SEND_ERROR.getMsg());
                return xiotNoticeLogDto;
            }
            String resultCode = sendSmsResponse.getCode();
            if (resultCode.equals("OK")) {
                log.info("短信发送成功");
                xiotNoticeLogDto.setResult("短信发送成功");
            }else{
                log.error("发送短信失败");
                switch (resultCode){  //具体情况参考 https://api.aliyun.com/new?spm=a2c4g.11186623.2.10.21fb5f30OtP8C4#/?product=Dysmsapi&api=SendSms&params={}&tab=MOCK&lang=JAVA
                    case "isv.MOBILE_NUMBER_ILLEGAL":
                        log.error("号码无效");
                        xiotNoticeLogDto.setException(new BusinessException(ErrorCodeEnum.SMS_INVALID_NUMBER));
                        xiotNoticeLogDto.setResult(ErrorCodeEnum.SMS_INVALID_NUMBER.getMsg());
                        break;
                    case "isv.BUSINESS_LIMIT_CONTROL":
                        log.error("触发小时级流控");
                        xiotNoticeLogDto.setException(new BusinessException(ErrorCodeEnum.SMS_BUSINESS_SEND_LIMIT));
                        xiotNoticeLogDto.setResult(ErrorCodeEnum.SMS_BUSINESS_SEND_LIMIT.getMsg());
                        break;
                    case "isv.DAY_LIMIT_CONTROL":
                        log.error("触发日发送限额");
                        xiotNoticeLogDto.setException( new BusinessException(ErrorCodeEnum.SMS_DAY_SEND_LIMIT));
                        xiotNoticeLogDto.setResult(ErrorCodeEnum.SMS_DAY_SEND_LIMIT.getMsg());
                        break;
                    case "isp.OUT_OF_SERVICE":
                        log.error("业务停机");
                        xiotNoticeLogDto.setException(new BusinessException(ErrorCodeEnum.SMS_OUT_OF_SERVICE));
                        xiotNoticeLogDto.setResult(ErrorCodeEnum.SMS_OUT_OF_SERVICE.getMsg());
                        break;
                    case "isv.SMS_TEMPLATE_ILLEGAL":
                        log.error("短信模板不合法");
                        xiotNoticeLogDto.setException(new BusinessException(ErrorCodeEnum.SMS_TEMPLATE_ILLEGAL));
                        xiotNoticeLogDto.setResult(ErrorCodeEnum.SMS_TEMPLATE_ILLEGAL.getMsg());
                    case "isv.SMS_SIGNATURE_ILLEGAL":
                        log.error("短信模板不合法");
                        xiotNoticeLogDto.setException(new BusinessException(ErrorCodeEnum.SMS_TEMPLATE_ILLEGAL));
                        xiotNoticeLogDto.setResult(ErrorCodeEnum.SMS_TEMPLATE_ILLEGAL.getMsg());
                }
            }
        } catch (ClientException e) {
            log.error("发送短信失败");
            log.error(e.getMessage());
            xiotNoticeLogDto.setResult(e.getErrCode());
            xiotNoticeLogDto.setException( new BusinessException(ErrorCodeEnum.SMS_SEND_FAILED));
        }
        return xiotNoticeLogDto;
    }
}
