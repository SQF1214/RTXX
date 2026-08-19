package com.goodyear.xiot.system.srv.web.rpc.mail;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.goodyear.xiot.base.controller.BaseClient;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.controller.BaseClient;
import com.goodyear.xiot.base.dto.AlarmInfo;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.mail.rpc.INoticeConfigGTYRpcApi;
import com.goodyear.xiot.system.srv.config.AlarmMailTemplateFactory;
import com.goodyear.xiot.system.srv.config.MailPropertiesConfig;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Resource;

import com.goodyear.xiot.system.srv.entity.TeamChangeLog;
import com.goodyear.xiot.system.srv.entity.WorkTeamUser;
import com.goodyear.xiot.system.srv.entity.XiotSystemUser;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemUserMapper;
import com.goodyear.xiot.system.srv.service.TeamChangeLogService;
import com.goodyear.xiot.system.srv.service.WorkTeamUserService;
import com.goodyear.xiot.system.srv.service.XiotNoticeSendLogService;
import com.goodyear.xiot.system.srv.service.XiotSystemUserService;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeSendLog;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.bind.annotation.RestController;

import static com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery;

/**
 * @author : TT
 * @date : 2025-08-01
 * @description :
 **/
@Slf4j
@RestController
public class NoticeGTYRpcFeignClient extends BaseClient implements INoticeConfigGTYRpcApi {

    @Autowired // NOSONAR
    private AlarmMailTemplateFactory templateFactory;
    @Resource // NOSONAR
    private MailAsyncService mailAsyncService;
    @Resource // NOSONAR
    XiotSystemUserService userService;
    @Resource // NOSONAR
    TeamChangeLogService teamChangeLogService;
    @Resource // NOSONAR
    WorkTeamUserService workTeamUserService;
    @Resource // NOSONAR
    XiotSystemUserMapper userMapper;
    @Resource
    private XiotNoticeSendLogService noticeSendLogService;


    @Override
    public R<String> sendSimpleByRole(String role, String subject, String content) {
        List<String> receivers;//邮箱

        List<String> roleList = new ArrayList<>();
        roleList.add(role);

        receivers = getMailByRoleNames(roleList);
        //去重
        receivers = receivers.stream().distinct().collect(Collectors.toList());

        log.info("sendSimpleByRole-发送邮件给：{}", JSON.toJSONString(receivers));
        mailAsyncService.sendBatchAsync(receivers, subject, content, null);

        return new R<>("邮件已提交异步发送");
    }

    @Override
    public R<String> sendEmailByBusinessTypeAndRole(String businessType, List<String> roleList, String businessKey,
                                                    Boolean includeHistoricalReceivers, String subject, String templateName,
                                                    AlarmInfo alarmInfo) {
        log.info("sendEmailByBusinessTypeAndRole-开始判断邮件规则");
        log.info("businessType:{}", businessType);
        log.info("roleList:{}", JSON.toJSONString(roleList));
        log.info("businessKey:{}", businessKey);
        log.info("includeHistoricalReceivers:{}", includeHistoricalReceivers);
        List<String> receivers = new ArrayList<>();//邮箱

        //rtem
        if(businessType.equals("rtem")){
            receivers = getMailByRoleNames(roleList);
        }

        //rtmc
        if(businessType.equals("rtmc")){//rtmc
            if (roleList.contains("rtmcsho")){
                //最后一条班组切换信息
                TeamChangeLog teamChangeLog = teamChangeLogService.getOne(new LambdaQueryWrapper<TeamChangeLog>()
                        .orderByDesc(TeamChangeLog::getId)
                        .last("LIMIT 1"));
                log.info("最新的班组切换信息:{}", JSON.toJSONString(teamChangeLog));

                //找到当前班组下的SHO人员,将对应邮箱放入receivers
                if(null != teamChangeLog){
                    List<WorkTeamUser> workTeamUserList = workTeamUserService.list(new LambdaQueryWrapper<WorkTeamUser>()
                            .eq(WorkTeamUser::getTeamId, teamChangeLog.getTeamId()));
                    if(null!=workTeamUserList && !workTeamUserList.isEmpty()){
                        List<Long> userIdList = new ArrayList<>();
                        for(WorkTeamUser workTeamUser : workTeamUserList){
                            userIdList.add(workTeamUser.getUserId());
                        }

                        List<XiotSystemUser> userList =  userMapper.getListByUserIdList(userIdList);
                        for(XiotSystemUser user : userList){
                            receivers.add(user.getMail());
                        }
                    }
                }
                log.info("根据班组查到的SHO人员邮箱:{}", JSON.toJSONString(receivers));

                //将roleList中的rtmcsho去掉
                roleList.remove("rtmcsho");
            }

            if(null != roleList && !roleList.isEmpty()){
                List<String> otherReceivers = getMailByRoleNames(roleList);
                log.info("根据其他角色查到的人员邮箱:{}", JSON.toJSONString(otherReceivers));
                if(null != otherReceivers && !otherReceivers.isEmpty()){
                    receivers.addAll(otherReceivers);
                }
            }

        }

        //如果需要发送给该业务的历史接收人
        if(null!=includeHistoricalReceivers && includeHistoricalReceivers){
            List<XiotNoticeSendLog> noticeSendLogList = noticeSendLogService.list(new LambdaQueryWrapper<XiotNoticeSendLog>()
                    .eq(XiotNoticeSendLog::getBusinessKey, businessKey)
                    .eq(XiotNoticeSendLog::getType, "email"));
            List<String> historicalReceivers = new ArrayList<>();
            for(XiotNoticeSendLog noticeSendLog : noticeSendLogList){
                List<String> emailList = JSON.parseArray(noticeSendLog.getReceiver(), String.class);
                historicalReceivers.addAll(emailList);
            }

            //去重
            historicalReceivers = historicalReceivers.stream().distinct().collect(Collectors.toList());
            log.info("根据历史发送记录查到的人员邮箱:{}", JSON.toJSONString(historicalReceivers));

            receivers.addAll(historicalReceivers);
        }

        if(receivers.isEmpty()){
            return new R<>("sendEmailByBusinessTypeAndRole-此次接收邮件的角色下没有用户，未发送邮件");
        }

        //去重
        receivers = receivers.stream().distinct().collect(Collectors.toList());

        Map<String, Object> params = convertToMap(alarmInfo);
        String content = templateFactory.buildTemplate(templateName, params);

        log.info("sendEmailByBusinessTypeAndRole-发送邮件给：{}", JSON.toJSONString(receivers));
        mailAsyncService.sendBatchAsync(receivers, subject, content, businessKey);

        return new R<>("邮件已提交异步发送");
    }

    public List<String> getMailByRoleNames(List<String> roleNames){
        List<String> receivers = userService.getMailByRoleNames(roleNames);
        return receivers;
    }
    public List<String> getMailByRoleNameAndLogin(List<String> roleNames){
        List<String> receivers = userService.getMailByRoleNameAndLogin(roleNames);
        return receivers;
    }

    private Map<String, Object> convertToMap(AlarmInfo info) {
        Map<String, Object> map = new HashMap<>();
        map.put("title", info.getTitle());
        map.put("level", info.getLevel());
        map.put("equipment", info.getEquipment());
        map.put("part", info.getPart());
        map.put("subPart", info.getSubPart());
        map.put("triggerTime", info.getTriggerTime());
        map.put("duration", info.getDuration());
        map.put("triggerCondition", info.getTriggerCondition());
        map.put("threshold", info.getThreshold());
        map.put("recoveryTime", info.getRecoveryTime());

        map.put("handler", info.getHandler());
        map.put("handleTime", info.getHandleTime());
        map.put("handleDescription", info.getHandleDescription());

        map.put("closer", info.getCloser());
        map.put("closeTime", info.getCloseTime());
        map.put("closeReason", info.getCloseReason());
        map.put("closeDescription", info.getCloseDescription());

        // 如果需要把批注展示为拼接字符串
        if (info.getComments() != null) {
            String comments = info.getComments().stream()
                .map(c -> String.format("[%s]  %s  :  %s", c.getTime(), c.getAuthor(), c.getContent()))
                .collect(Collectors.joining("\n"));
            map.put("comments", comments);
        } else {
            map.put("comments", "");
        }
        return map;
    }
}
