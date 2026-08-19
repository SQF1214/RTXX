package com.goodyear.xiot.system.srv.job;

import com.goodyear.xiot.system.srv.service.XiotSystemLogService;
import com.goodyear.xiot.system.srv.service.XiotSystemLogService;
import lombok.extern.slf4j.Slf4j;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
@Component
@Slf4j
public class LogJob {
    @Autowired // NOSONAR
    private XiotSystemLogService xiotSystemLogService;
    @SchedulerLock(name = "LogJob.delLogJob")
    @Scheduled(cron = "0 0 3 * * ?")
    public void delLogJob() {
        xiotSystemLogService.delLogTask();
    }

}
