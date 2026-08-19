package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.system.api.model.vo.XiotSystemUsergroupVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemUsergroup;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemUsergroupMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemUserService;
import com.goodyear.xiot.system.srv.service.XiotSystemUsergroupUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class XiotSystemUsergroupServiceImplTest {

    @InjectMocks
    private XiotSystemUsergroupServiceImpl usergroupService;

    @Mock
    private XiotSystemUserService userService;

    @Mock
    private XiotSystemUsergroupUserService usergroupUserService;

    @Mock
    private XiotSystemUsergroupMapper usergroupMapper;

    @Mock
    private BaseMapper<XiotSystemUsergroup> baseMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        
        // 设置反射字段以避免 getBaseMapper 相关的 NullPointerException
        try {
            java.lang.reflect.Field mapperField = usergroupService.getClass().getSuperclass().getDeclaredField("baseMapper");
            mapperField.setAccessible(true);
            mapperField.set(usergroupService, baseMapper);
            
            // 为ServiceImpl设置usergroupMapper字段
            java.lang.reflect.Field usergroupMapperField = usergroupService.getClass().getDeclaredField("usergroupMapper");
            usergroupMapperField.setAccessible(true);
            usergroupMapperField.set(usergroupService, usergroupMapper);
        } catch (Exception e) {
            // 忽略异常
        }
    }


    @Test
    void testAddGroupSuccess() {
        // 准备测试数据
        XiotSystemUsergroupVo input = new XiotSystemUsergroupVo();
        input.setName("newGroup");
        input.setCreateBy(1L);
        
        XiotSystemUsergroup entity = new XiotSystemUsergroup();
        entity.setId(1L);
        entity.setName("newGroup");
        entity.setCreateBy(1L);
        
        when(baseMapper.selectList(any(QueryWrapper.class))).thenReturn(new ArrayList<>());
        when(baseMapper.insert(any(XiotSystemUsergroup.class))).thenReturn(1);
        when(userService.getNameById(1L)).thenReturn("testUser");

        // 执行测试
        XiotSystemUsergroupVo result = usergroupService.addGroup(input);
        
        // 验证结果
        assertNotNull(result);
        assertEquals("newGroup", result.getName());
        assertEquals("testUser", result.getCreateName());
    }

    @Test
    void testAddGroupWithDuplicateName() {
        // 准备测试数据
        XiotSystemUsergroupVo input = new XiotSystemUsergroupVo();
        input.setName("existingGroup");
        
        XiotSystemUsergroup existingGroup = new XiotSystemUsergroup();
        existingGroup.setId(1L);
        existingGroup.setName("existingGroup");
        
        List<XiotSystemUsergroup> existingGroups = new ArrayList<>();
        existingGroups.add(existingGroup);
        
        when(baseMapper.selectList(any(QueryWrapper.class))).thenReturn(existingGroups);

        // 执行测试和验证
        assertThrows(BusinessException.class, () -> {
            usergroupService.addGroup(input);
        });
    }

    @Test
    void testUpdateGroupSuccess() {
        // 准备测试数据
        XiotSystemUsergroupVo input = new XiotSystemUsergroupVo();
        input.setId(1L);
        input.setName("updatedGroup");
        input.setCreateBy(1L);
        
        XiotSystemUsergroup entity = new XiotSystemUsergroup();
        entity.setId(1L);
        entity.setName("updatedGroup");
        entity.setCreateBy(1L);
        
        when(baseMapper.selectList(any(QueryWrapper.class))).thenReturn(new ArrayList<>());
        when(baseMapper.updateById(any(XiotSystemUsergroup.class))).thenReturn(1);
        when(userService.getNameById(1L)).thenReturn("testUser");

        // 执行测试
        XiotSystemUsergroupVo result = usergroupService.updateGroup(input);
        
        // 验证结果
        assertNotNull(result);
        assertEquals("updatedGroup", result.getName());
        assertEquals("testUser", result.getCreateName());
    }

    @Test
    void testUpdateGroupWithDuplicateName() {
        // 准备测试数据
        XiotSystemUsergroupVo input = new XiotSystemUsergroupVo();
        input.setId(2L);
        input.setName("existingGroup");
        
        XiotSystemUsergroup existingGroup = new XiotSystemUsergroup();
        existingGroup.setId(1L);
        existingGroup.setName("existingGroup");
        
        List<XiotSystemUsergroup> existingGroups = new ArrayList<>();
        existingGroups.add(existingGroup);
        
        QueryWrapper<XiotSystemUsergroup> queryWrapper = new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemUsergroup::getName, "existingGroup");
        queryWrapper.lambda().ne(XiotSystemUsergroup::getId, 2L);
        
        when(baseMapper.selectList(any(QueryWrapper.class))).thenReturn(existingGroups);

        // 执行测试和验证
        assertThrows(BusinessException.class, () -> {
            usergroupService.updateGroup(input);
        });
    }

    @Test
    void testDeleteGroupSuccess() {
        // 准备测试数据
        Long groupId = 1L;
        
        when(usergroupUserService.getListByGroupId(groupId)).thenReturn(new ArrayList<>());
        when(baseMapper.deleteById(groupId)).thenReturn(1);

        // 执行测试
        usergroupService.deleteGroup(groupId);
        
        // 验证结果
        verify(baseMapper, times(1)).deleteById(groupId);
    }

    @Test
    void testDeleteGroupWithUsers() {
        // 准备测试数据
        Long groupId = 1L;
        
        List<Object> userList = new ArrayList<>();
        userList.add(new Object());
        
        when(usergroupUserService.getListByGroupId(groupId)).thenReturn(userList);

        // 执行测试和验证
        assertThrows(BusinessException.class, () -> {
            usergroupService.deleteGroup(groupId);
        });
    }
}