package com.goodyear.xiot.alarm.srv.client;

import com.goodyear.xiot.base.dto.AlarmInfo;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.mail.rpc.INoticeConfigGTYRpcApi;
import com.goodyear.xiot.system.api.model.dto.notice.XiotSendNoticeDto;
import com.goodyear.xiot.system.api.model.vo.TeamChangeLogVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDictVo;
import com.goodyear.xiot.system.api.notice.rpc.INoticeRpcApi;
import com.goodyear.xiot.system.api.service.ISystemRpcApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class SystemRpcClient {

    @Autowired // NOSONAR
    private INoticeRpcApi noticeRpcApi;
    @Autowired // NOSONAR
    private INoticeConfigGTYRpcApi noticeConfigRpcApi;
    @Autowired // NOSONAR
    private ISystemRpcApi systemRpcApi;

    public Map<Long,String> getUserIdUsernameMap(List<Long> userIds){
        R<Map<Long,String>> r = systemRpcApi.getUserIdUsernameMap(userIds);
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }

    public List<XiotSystemDictVo> getDictList(String type){
        try {
            List<XiotSystemDictVo> r = systemRpcApi.getDictList(0L,100L,type);
            return r;
        }catch (Exception e){
            log.info("sssssssss"+e.toString());
        }
        return null;

    }

    public void sendNotice(XiotSendNoticeDto sendNoticeDto){
        noticeRpcApi.sendNotice(sendNoticeDto);//todo 统一异常处理
    }

    public String sendSimpleByRole(String role,String subject,String content){
        R<String> r = noticeConfigRpcApi.sendSimpleByRole(role,subject,content);
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }

    public String sendEmailByBusinessTypeAndRole(String businessType, List<String> roleList, String businessKey,
                                                 Boolean includeHistoricalReceivers, String subject, String template, AlarmInfo alarmInfo){
        R<String> r = noticeConfigRpcApi.sendEmailByBusinessTypeAndRole(businessType,roleList,businessKey,includeHistoricalReceivers,subject,template,alarmInfo);
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }

    public List<TeamChangeLogVo> getTeamWorkTime(LocalDateTime startTime, LocalDateTime endTime){
        R<List<TeamChangeLogVo>> r = systemRpcApi.getTeamWorkTime(startTime,endTime);
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }
}
