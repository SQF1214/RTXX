package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemAppAccountVo;
import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemAppVo;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.MqttUserService;
import com.goodyear.xiot.system.srv.service.XiotSystemAppAccountService;
import com.goodyear.xiot.system.srv.service.XiotSystemSubscribeService;
import com.goodyear.xiot.system.srv.service.XiotSystemUserService;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.entity.XiotSystemApp;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.entity.XiotSystemAppAccount;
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

class XiotSystemAppServiceImplTest {

    @InjectMocks
    private XiotSystemAppServiceImpl appService;

    @Mock
    private XiotSystemUserService userService;

    @Mock
    private XiotSystemSubscribeService subscribeService;

    @Mock
    private XiotSystemAppAccountService appAccountsService;

    @Mock
    private MqttUserService mqttUserService;

    @Mock
    private BaseMapper<XiotSystemApp> baseMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        // 设置反射字段以避免 getBaseMapper 相关的 NullPointerException
        try {
            java.lang.reflect.Field mapperField = appService.getClass().getSuperclass().getDeclaredField("baseMapper");
            mapperField.setAccessible(true);
            mapperField.set(appService, baseMapper);
        } catch (Exception e) {
            // 忽略异常
        }
        
        // 模拟 BizContext
        try {
            java.lang.reflect.Field roleListField = BizContext.class.getDeclaredField("roleList");
            roleListField.setAccessible(true);
            List<String> roleList = new ArrayList<>();
            roleList.add("admin");
            roleListField.set(null, roleList);
        } catch (Exception e) {
            // 忽略异常
        }
    }



    @Test
    void testAddAppWithDuplicateName() {
        // 准备测试数据
        XiotSystemAppVo inputVo = new XiotSystemAppVo();
        inputVo.setName("existingApp");
        inputVo.setCreateBy(1L);

        XiotSystemApp existingApp = new XiotSystemApp();
        existingApp.setId(1L);
        existingApp.setName("existingApp");
        existingApp.setCreateBy(1L);

        List<XiotSystemApp> existingApps = new ArrayList<>();
        existingApps.add(existingApp);

        when(baseMapper.selectList(any(QueryWrapper.class))).thenReturn(existingApps);

        // 执行测试和验证
        assertThrows(BusinessException.class, () -> {
            appService.addApp(inputVo);
        });
    }

    @Test
    void testUpdateAppSuccess() {
        // 准备测试数据
        XiotSystemAppVo inputVo = new XiotSystemAppVo();
        inputVo.setId(1L);
        inputVo.setName("updatedApp");
        inputVo.setCreateBy(1L);

        XiotSystemApp app = new XiotSystemApp();
        app.setId(1L);
        app.setName("updatedApp");
        app.setCreateBy(1L);

        when(baseMapper.selectList(any(QueryWrapper.class))).thenReturn(new ArrayList<>());
        when(baseMapper.updateById(any(XiotSystemApp.class))).thenReturn(1);
        when(userService.getNameById(1L)).thenReturn("testUser");

        // 执行测试
        XiotSystemAppVo result = appService.updateApp(inputVo);

        // 验证结果
        assertNotNull(result);
        assertEquals("updatedApp", result.getName());
        assertEquals("testUser", result.getCreateName());
        verify(baseMapper, times(1)).updateById(any(XiotSystemApp.class));
    }

    @Test
    void testUpdateAppWithDuplicateName() {
        // 准备测试数据
        XiotSystemAppVo inputVo = new XiotSystemAppVo();
        inputVo.setId(2L);
        inputVo.setName("existingApp");
        inputVo.setCreateBy(1L);

        XiotSystemApp existingApp = new XiotSystemApp();
        existingApp.setId(1L);
        existingApp.setName("existingApp");
        existingApp.setCreateBy(1L);

        List<XiotSystemApp> existingApps = new ArrayList<>();
        existingApps.add(existingApp);

        QueryWrapper<XiotSystemApp> queryWrapper = new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemApp::getName, "existingApp");
        queryWrapper.lambda().ne(XiotSystemApp::getId, 2L);

        when(baseMapper.selectList(any(QueryWrapper.class))).thenReturn(existingApps);

        // 执行测试和验证
        assertThrows(BusinessException.class, () -> {
            appService.updateApp(inputVo);
        });
    }

    @Test
    void testDeleteAppSuccess() {
        // 准备测试数据
        Long appId = 1L;

        when(subscribeService.getListByAppId(appId)).thenReturn(new ArrayList<>());
        doNothing().when(appAccountsService).removeAccountByAppId(appId);
        when(baseMapper.deleteById(appId)).thenReturn(1);

        // 执行测试
        appService.deleteApp(appId);

        // 验证结果
        verify(appAccountsService, times(1)).removeAccountByAppId(appId);
        verify(baseMapper, times(1)).deleteById(appId);
    }

    @Test
    void testDeleteAppWithSubscriptions() {
        // 准备测试数据
        Long appId = 1L;

        List<Object> subscriptionList = new ArrayList<>();
        subscriptionList.add(new Object());

        when(subscribeService.getListByAppId(appId)).thenReturn(subscriptionList);

        // 执行测试和验证
        assertThrows(BusinessException.class, () -> {
            appService.deleteApp(appId);
        });
    }


    @Test
    void testGetNameByIdNotFound() {
        // 准备测试数据
        Long appId = 1L;

        when(baseMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);

        // 执行测试
        String result = appService.getNameById(appId);

        // 验证结果
        assertNull(result);
    }


    @Test
    void testAppValidFailure() {
        // 准备测试数据
        String appKey = "testKey";
        String appCode = "testCode";

        when(baseMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);

        // 执行测试
        boolean result = appService.appValid(appKey, appCode);

        // 验证结果
        assertFalse(result);
    }
}