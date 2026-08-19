package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.system.srv.entity.XiotSystemUserRole;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemUserRoleMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemUserRoleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class XiotSystemUserRoleServiceImplTest {

    @InjectMocks
    private XiotSystemUserRoleServiceImpl userRoleService;

    @Mock
    private XiotSystemUserRoleMapper userRoleMapper;

    @Mock
    private BaseMapper<XiotSystemUserRole> baseMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        
        // 设置反射字段以避免 getBaseMapper 相关的 NullPointerException
        try {
            java.lang.reflect.Field mapperField = userRoleService.getClass().getSuperclass().getDeclaredField("baseMapper");
            mapperField.setAccessible(true);
            mapperField.set(userRoleService, baseMapper);
        } catch (Exception e) {
            // 忽略异常
        }
    }

    @Test
    void testUserRoleServiceInitialization() {
        // 这是一个简单的测试，因为 XiotSystemUserRoleServiceImpl 没有自定义方法
        // 只是测试类是否能正确初始化
        assertNotNull(userRoleService);
    }
}