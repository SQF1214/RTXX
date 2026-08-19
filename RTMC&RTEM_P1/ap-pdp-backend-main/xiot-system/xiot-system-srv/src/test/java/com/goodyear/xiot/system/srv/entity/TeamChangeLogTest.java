package com.goodyear.xiot.system.srv.entity;

import org.junit.Test;
import java.time.LocalDateTime;
import static org.junit.Assert.*;

public class TeamChangeLogTest {

    @Test
    public void testTeamChangeLogGettersAndSetters() {
        TeamChangeLog teamChangeLog = new TeamChangeLog();
        
        // 测试基本属性
        Long id = 1L;
        Long teamId = 100L;
        Long laseTeamId = 200L;
        Long laseTeamChangeId = 300L;
        LocalDateTime startTime = LocalDateTime.now();
        LocalDateTime endTime = LocalDateTime.now();

        // 设置属性
        teamChangeLog.setId(id);
        teamChangeLog.setTeamId(teamId);
        teamChangeLog.setLaseTeamId(laseTeamId);
        teamChangeLog.setLaseTeamChangeId(laseTeamChangeId);
        teamChangeLog.setStartTime(startTime);
        teamChangeLog.setEndTime(endTime);

        // 验证属性
        assertEquals(id, teamChangeLog.getId());
        assertEquals(teamId, teamChangeLog.getTeamId());
        assertEquals(laseTeamId, teamChangeLog.getLaseTeamId());
        assertEquals(laseTeamChangeId, teamChangeLog.getLaseTeamChangeId());
        assertEquals(startTime, teamChangeLog.getStartTime());
        assertEquals(endTime, teamChangeLog.getEndTime());
    }

    @Test
    public void testPkVal() {
        TeamChangeLog teamChangeLog = new TeamChangeLog();
        teamChangeLog.setId(1L);
        assertEquals(1L, teamChangeLog.pkVal());
    }
}