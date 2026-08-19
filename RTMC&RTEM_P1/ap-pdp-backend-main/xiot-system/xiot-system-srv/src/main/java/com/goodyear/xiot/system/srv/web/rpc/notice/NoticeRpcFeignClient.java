package com.goodyear.xiot.system.srv.web.rpc.notice;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.api.model.dto.notice.*;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotNoticeConfigService;
import com.goodyear.xiot.system.srv.service.XiotNoticeSendLogService;
import com.goodyear.xiot.system.srv.service.XiotNoticeTemplateService;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeConfig;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeSendLog;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeTemplate;
import com.goodyear.xiot.system.srv.web.frontend.notice.util.EmailUtil;
import com.goodyear.xiot.system.srv.web.frontend.notice.util.SmsUtil;
import com.goodyear.xiot.base.constant.XiotConstant;
import com.goodyear.xiot.base.controller.BaseClient;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.exception.ErrorCodeEnum;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.base.utils.StringUtil;
import com.goodyear.xiot.system.api.notice.rpc.INoticeRpcApi;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotNoticeConfigService;
import com.goodyear.xiot.system.srv.service.XiotNoticeSendLogService;
import com.goodyear.xiot.system.srv.service.XiotNoticeTemplateService;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeConfig;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeSendLog;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeTemplate;
import com.goodyear.xiot.system.srv.web.frontend.notice.util.EmailUtil;
import com.goodyear.xiot.system.srv.web.frontend.notice.util.SmsUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RestController
public class NoticeRpcFeignClient extends BaseClient implements INoticeRpcApi {

    @Autowired // NOSONAR
    private XiotNoticeConfigService configService;
    @Autowired // NOSONAR
    private XiotNoticeTemplateService templateService;
    @Autowired // NOSONAR
    private XiotNoticeSendLogService logService;

    @Override
    public R<String> sendNotice(@NotNull  @RequestBody XiotSendNoticeDto dto) {

        log.info("sendNotice收到数据:" + JSON.toJSON(dto));

        R<String> r = new R<>();

        if (dto.getNoticeTemplateId()!=null){

            XiotNoticeTemplate template = templateService.getByIdFromAll(dto.getNoticeTemplateId());
            if (template ==null ){
                throw new BusinessException(ErrorCodeEnum.NOTICE_TEMPLATE_NOT_FOUND);
            }

            //使用template中的tenantId
            BizContext.setTenantId(template.getTenantId());

            //dto中的值为空时使用数据库中的值
            BeanCopyUtil.copyProperties(dto,template, BeanCopyUtil.getNullPropertyNames(dto));
            BeanCopyUtil.copyProperties(template,dto);
        }

        if (dto.getNoticeConfigId()!=null){

            XiotNoticeConfig config = configService.getByIdFromAll(dto.getNoticeConfigId());
            if (config ==null ){
                throw new BusinessException(ErrorCodeEnum.NOTICE_CONFIG_NOT_FOUND);
            }

            //使用config中的tenantId
            BizContext.setTenantId(config.getTenantId());

            //dto中的值为空时使用数据库中的值
            BeanCopyUtil.copyProperties(dto,config, BeanCopyUtil.getNullPropertyNames(dto));
            BeanCopyUtil.copyProperties(config,dto);
        }

        switch (dto.getNoticeTypeCode()) {
            case XiotConstant.DICT_VALUE_NOTICE_TYPE_EMAIL:
                XiotEmailSendDto emailSendDto = new XiotEmailSendDto();
                BeanCopyUtil.copyProperties(dto,emailSendDto);
                return sendEmail(emailSendDto);
            case XiotConstant.DICT_VALUE_NOTICE_TYPE_SMS:
                XiotSmsSendDto smsSendDto = new XiotSmsSendDto();
                BeanCopyUtil.copyProperties(dto,smsSendDto);
                return sendMessage(smsSendDto);
            default:
        }
        return r;
    }

    @Override
    public R<String> sendMessage(@NotNull  @RequestBody XiotSmsSendDto smsSendDto) {

        log.info("sendMessage收到数据:" + JSON.toJSON(smsSendDto));

        R<String> r = new R<>();
        XiotNoticeLogDto xiotNoticeLogDto = SmsUtil.sendSmsMessage(smsSendDto);
        XiotNoticeSendLog log  = new XiotNoticeSendLog();
        log.setContent(xiotNoticeLogDto.getContent());
        log.setCreateTime(xiotNoticeLogDto.getCreateTime());
        log.setId(xiotNoticeLogDto.getId());
        log.setParam(xiotNoticeLogDto.getParam());
        log.setReceiver(xiotNoticeLogDto.getReceiver());
        log.setResult(xiotNoticeLogDto.getResult());
        log.setType(xiotNoticeLogDto.getType());
        //String xid = RootContext.getXID();
        //RootContext.unbind();//解绑
        logService.save(log);
        //RootContext.bind(xid);//再绑回来
        if (xiotNoticeLogDto.getException()!=null){
            throw xiotNoticeLogDto.getException();
        }
        r.setMsg(log.getResult());
        r.setCode(R.SUCCESS);

        return r;
    }


    @Override
    public R<String> sendEmail(@NotNull  @RequestBody XiotEmailSendDto emailSendDto) {

        log.info("sendEmail收到数据:" + JSON.toJSON(emailSendDto));
        log.info("mail--" + emailSendDto.getSender() + "-" + emailSendDto.getEmileTitle() + "-" + emailSendDto.getContent());
        R<String> r = new R<>();
        XiotNoticeLogDto xiotNoticeLogDto = EmailUtil.sendEmail(emailSendDto);
        XiotNoticeSendLog log  = new XiotNoticeSendLog();
        log.setContent(xiotNoticeLogDto.getContent());
        log.setCreateTime(xiotNoticeLogDto.getCreateTime());
        log.setId(xiotNoticeLogDto.getId());
        log.setParam(xiotNoticeLogDto.getParam());
        log.setReceiver(xiotNoticeLogDto.getReceiver());
        log.setResult(xiotNoticeLogDto.getResult());
        log.setType(xiotNoticeLogDto.getType());
        //String xid = RootContext.getXID();
        //RootContext.unbind();//解绑
        logService.save(log);
        //RootContext.bind(xid);//再绑回来
        if (xiotNoticeLogDto.getException()!=null){
            throw xiotNoticeLogDto.getException();
        }
        r.setMsg(log.getResult());
        r.setCode(R.SUCCESS);
        return r;
    }

    @Override
    public R<IPage<XiotNoticeSendLogDto>> getNoticeSendLog(@RequestParam(value = "current") Long current,
                                                           @RequestParam(value = "size") Long size,
                                                           @RequestParam(value = "type",required = false) String noticeType,
                                                           @RequestParam(value = "startTime", required = false) String startTime,
                                                           @RequestParam(value = "endTime", required = false) String endTime) {

        R<IPage<XiotNoticeSendLogDto>> iPageR = new R<>();
        IPage<XiotNoticeSendLog> iPage = new Page<>(current, size);
        QueryWrapper<XiotNoticeSendLog> queryWrapper = new QueryWrapper<>();
        queryWrapper.lambda().ge(StringUtil.isEmpty(noticeType),XiotNoticeSendLog::getType,noticeType);
        queryWrapper.lambda().between(!StringUtil.isEmpty(startTime) && !StringUtil.isEmpty(endTime), XiotNoticeSendLog::getCreateTime, LocalDateTime.parse(startTime), LocalDateTime.parse(endTime));
        IPage<XiotNoticeSendLog> rPage = logService.page(iPage, queryWrapper);
        IPage<XiotNoticeSendLogDto> myPage = new Page<>();
        BeanCopyUtil.copyProperties(rPage, myPage);
        iPageR.setData(myPage);
        return iPageR;
    }


    @Deprecated
    @Override
    public R<List<XiotSmsTemplateDto>> getSmsTemplate() {
//        List<XiotSmsTemplate> list = xiotSmsTemplateService.list(new QueryWrapper<>());
//        R<List<XiotSmsTemplateDto>> r = new R<>();
//        List<XiotSmsTemplateDto> templateDtos = BeanCopyUtil.copyListProperties(list, XiotSmsTemplateDto::new);
//        r.setData(templateDtos);
//        r.setCode(R.SUCCESS);
        return null;
    }
}
