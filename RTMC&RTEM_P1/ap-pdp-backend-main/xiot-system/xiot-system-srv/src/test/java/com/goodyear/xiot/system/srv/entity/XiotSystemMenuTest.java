package com.goodyear.xiot.system.srv.entity;

import org.junit.Test;
import java.time.LocalDateTime;
import static org.junit.Assert.*;

public class XiotSystemMenuTest {

    @Test
    public void testXiotSystemMenuGettersAndSetters() {
        XiotSystemMenu menu = new XiotSystemMenu();
        
        // 测试基本属性
        Long menuId = 1L;
        Long parentId = 0L;
        String name = "System Menu";
        String url = "/system";
        String perms = "system:list,system:create";
        Long type = 1L;
        String icon = "icon-system";
        Long orderNum = 1L;
        String ext = "extension";
        Integer moveCount = 0;
        Boolean isRequired = true;
        LocalDateTime createTime = LocalDateTime.now();
        LocalDateTime updateTime = LocalDateTime.now();

        // 设置属性
        menu.setMenuId(menuId);
        menu.setParentId(parentId);
        menu.setName(name);
        menu.setUrl(url);
        menu.setPerms(perms);
        menu.setType(type);
        menu.setIcon(icon);
        menu.setOrderNum(orderNum);
        menu.setExt(ext);
        menu.setMoveCount(moveCount);
        menu.setIsRequired(isRequired);
        menu.setCreateTime(createTime);
        menu.setUpdateTime(updateTime);

        // 验证属性
        assertEquals(menuId, menu.getMenuId());
        assertEquals(parentId, menu.getParentId());
        assertEquals(name, menu.getName());
        assertEquals(url, menu.getUrl());
        assertEquals(perms, menu.getPerms());
        assertEquals(type, menu.getType());
        assertEquals(icon, menu.getIcon());
        assertEquals(orderNum, menu.getOrderNum());
        assertEquals(ext, menu.getExt());
        assertEquals(moveCount, menu.getMoveCount());
        assertEquals(isRequired, menu.getIsRequired());
        assertEquals(createTime, menu.getCreateTime());
        assertEquals(updateTime, menu.getUpdateTime());
    }

    @Test
    public void testPkVal() {
        XiotSystemMenu menu = new XiotSystemMenu();
        menu.setMenuId(1L);
        assertEquals(1L, menu.pkVal());
    }
}