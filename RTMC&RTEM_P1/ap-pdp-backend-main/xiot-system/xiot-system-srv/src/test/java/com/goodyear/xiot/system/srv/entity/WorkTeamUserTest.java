package com.goodyear.xiot.system.srv.entity;

import org.junit.Test;
import static org.junit.Assert.*;

public class WorkTeamUserTest {

    @Test
    public void testWorkTeamUserGettersAndSetters() {
        WorkTeamUser workTeamUser = new WorkTeamUser();
        
        // 测试基本属性
        Long id = 1L;
        Long userId = 100L;
        Long teamId = 200L;
        String isAdmin = "1";
        String userName = "testUser";
        String teamName = "testTeam";
        String search = "testSearch";

        // 设置属性
        workTeamUser.setId(id);
        workTeamUser.setUserId(userId);
        workTeamUser.setTeamId(teamId);
        workTeamUser.setIsAdmin(isAdmin);
        workTeamUser.setUserName(userName);
        workTeamUser.setTeamName(teamName);
        workTeamUser.setSearch(search);

        // 验证属性
        assertEquals(id, workTeamUser.getId());
        assertEquals(userId, workTeamUser.getUserId());
        assertEquals(teamId, workTeamUser.getTeamId());
        assertEquals(isAdmin, workTeamUser.getIsAdmin());
        assertEquals(userName, workTeamUser.getUserName());
        assertEquals(teamName, workTeamUser.getTeamName());
        assertEquals(search, workTeamUser.getSearch());
    }

    @Test
    public void testPkVal() {
        WorkTeamUser workTeamUser = new WorkTeamUser();
        workTeamUser.setId(1L);
        assertEquals(1L, workTeamUser.pkVal());
    }
}