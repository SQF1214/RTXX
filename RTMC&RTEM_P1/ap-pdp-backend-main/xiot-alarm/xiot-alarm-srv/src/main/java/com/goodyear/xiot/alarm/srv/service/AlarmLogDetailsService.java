package com.goodyear.xiot.alarm.srv.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.alarm.srv.entity.AlarmLog;
import com.goodyear.xiot.alarm.srv.entity.AlarmLogDetails;
import com.goodyear.xiot.base.dto.AlarmInfo;
import java.util.List;
import javax.validation.Valid;

/**
 * <p>
 * 报警记录详情表 服务类
 * </p>
 *
 * @author SPF
 * @since 2025-07-24
 */
public interface AlarmLogDetailsService extends IService<AlarmLogDetails> {


    List<AlarmLogDetails> detailGTY(Long alarmLogId);

    String addDetails(@Valid AlarmLogDetails logDetails);

    boolean updateDetails(AlarmLogDetails logDetails);

    // 构建邮箱信息
    AlarmInfo buildInfo(Long alarmLogId);
    AlarmInfo buildInfo(Long alarmLogId, Integer duration);

    void sendEmail(AlarmLog alarmLog, String businessType, List<String> roleList,
                   Boolean includeHistoricalReceivers, String subject, String template, Integer duration);
}
