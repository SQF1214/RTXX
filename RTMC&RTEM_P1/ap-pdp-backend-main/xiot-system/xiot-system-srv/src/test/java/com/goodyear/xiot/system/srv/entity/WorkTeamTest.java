package com.goodyear.xiot.system.srv.entity;

import org.junit.Test;
import java.time.LocalDateTime;
import static org.junit.Assert.*;

public class WorkTeamTest {

    @Test
    public void testWorkTeamGettersAndSetters() {
        WorkTeam workTeam = new WorkTeam();
        
        // 测试基本属性
        Long id = 1L;
        String teamName = "Test Team";
        LocalDateTime createTime = LocalDateTime.now();
        LocalDateTime updateTime = LocalDateTime.now();

        // 设置属性
        workTeam.setId(id);
        workTeam.setTeamName(teamName);
        workTeam.setCreateTime(createTime);
        workTeam.setUpdateTime(updateTime);

        // 验证属性
        assertEquals(id, workTeam.getId());
        assertEquals(teamName, workTeam.getTeamName());
        assertEquals(createTime, workTeam.getCreateTime());
        assertEquals(updateTime, workTeam.getUpdateTime());
    }

    @Test
    public void testPkVal() {
        WorkTeam workTeam = new WorkTeam();
        workTeam.setId(1L);
        assertEquals(1L, workTeam.pkVal());
    }
}