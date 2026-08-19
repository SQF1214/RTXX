package com.goodyear.xiot.alarm.srv.client;

import com.goodyear.xiot.base.dto.AlarmInfo;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.mail.rpc.INoticeConfigGTYRpcApi;
import com.goodyear.xiot.system.api.model.dto.notice.XiotSendNoticeDto;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDictVo;
import com.goodyear.xiot.system.api.notice.rpc.INoticeRpcApi;
import com.goodyear.xiot.system.api.service.ISystemRpcApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SystemRpcClientTest {

    @InjectMocks
    private SystemRpcClient systemRpcClient;

    @Mock
    private INoticeRpcApi noticeRpcApi;

    @Mock
    private INoticeConfigGTYRpcApi noticeConfigRpcApi;

    @Mock
    private ISystemRpcApi systemRpcApi;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        // 使用反射设置私有字段
        try {
            java.lang.reflect.Field noticeRpcApiField = SystemRpcClient.class.getDeclaredField("noticeRpcApi");
            noticeRpcApiField.setAccessible(true);
            noticeRpcApiField.set(systemRpcClient, noticeRpcApi);
            
            java.lang.reflect.Field noticeConfigRpcApiField = SystemRpcClient.class.getDeclaredField("noticeConfigRpcApi");
            noticeConfigRpcApiField.setAccessible(true);
            noticeConfigRpcApiField.set(systemRpcClient, noticeConfigRpcApi);
            
            java.lang.reflect.Field systemRpcApiField = SystemRpcClient.class.getDeclaredField("systemRpcApi");
            systemRpcApiField.setAccessible(true);
            systemRpcApiField.set(systemRpcClient, systemRpcApi);
        } catch (Exception e) {
            fail("Failed to set private fields via reflection: " + e.getMessage());
        }
    }

    @Test
    void testGetUserIdUsernameMap_Success() {
        // 准备测试数据
        List<Long> userIds = new ArrayList<>();
        userIds.add(1L);
        userIds.add(2L);
        
        Map<Long, String> userMap = new HashMap<>();
        userMap.put(1L, "user1");
        userMap.put(2L, "user2");
        
        R<Map<Long, String>> response = new R<>(userMap);

        // 设置mock行为
        when(systemRpcApi.getUserIdUsernameMap(userIds)).thenReturn(response);

        // 执行测试
        Map<Long, String> result = systemRpcClient.getUserIdUsernameMap(userIds);

        // 验证结果
        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("user1", result.get(1L));
        assertEquals("user2", result.get(2L));
        verify(systemRpcApi).getUserIdUsernameMap(userIds);
    }

    @Test
    void testGetUserIdUsernameMap_Failure() {
        // 准备测试数据
        List<Long> userIds = new ArrayList<>();
        userIds.add(1L);
        userIds.add(2L);
        
        R<Map<Long, String>> response = new R<>();
        response.setCode(R.FAIL);

        // 设置mock行为
        when(systemRpcApi.getUserIdUsernameMap(userIds)).thenReturn(response);

        // 执行测试
        Map<Long, String> result = systemRpcClient.getUserIdUsernameMap(userIds);

        // 验证结果
        assertNull(result);
        verify(systemRpcApi).getUserIdUsernameMap(userIds);
    }

    @Test
    void testGetDictList_Success() {
        // 准备测试数据
        String type = "testType";
        List<XiotSystemDictVo> dictList = new ArrayList<>();
        XiotSystemDictVo dictVo = new XiotSystemDictVo();
        dictList.add(dictVo);

        // 设置mock行为
        when(systemRpcApi.getDictList(0L, 100L, type)).thenReturn(dictList);

        // 执行测试
        List<XiotSystemDictVo> result = systemRpcClient.getDictList(type);

        // 验证结果
        assertNotNull(result);
        assertEquals(1, result.size());
        verify(systemRpcApi).getDictList(0L, 100L, type);
    }

    @Test
    void testGetDictList_Exception() {
        // 准备测试数据
        String type = "testType";

        // 设置mock行为
        when(systemRpcApi.getDictList(0L, 100L, type)).thenThrow(new RuntimeException("Test exception"));

        // 执行测试
        List<XiotSystemDictVo> result = systemRpcClient.getDictList(type);

        // 验证结果
        assertNull(result);
        verify(systemRpcApi).getDictList(0L, 100L, type);
    }

    @Test
    void testSendNotice() {
        // 准备测试数据
        XiotSendNoticeDto sendNoticeDto = new XiotSendNoticeDto();

        // 执行测试
        systemRpcClient.sendNotice(sendNoticeDto);

        // 验证结果
        verify(noticeRpcApi).sendNotice(sendNoticeDto);
    }

    @Test
    void testSendSimpleByRole_Success() {
        // 准备测试数据
        String role = "admin";
        String subject = "Test Subject";
        String content = "Test Content";
        String resultStr = "success";
        R<String> response = new R<>(resultStr);

        // 设置mock行为
        when(noticeConfigRpcApi.sendSimpleByRole(role, subject, content)).thenReturn(response);

        // 执行测试
        String result = systemRpcClient.sendSimpleByRole(role, subject, content);

        // 验证结果
        assertNotNull(result);
        assertEquals(resultStr, result);
        verify(noticeConfigRpcApi).sendSimpleByRole(role, subject, content);
    }

    @Test
    void testSendSimpleByRole_Failure() {
        // 准备测试数据
        String role = "admin";
        String subject = "Test Subject";
        String content = "Test Content";
        R<String> response = new R<>();
        response.setCode(R.FAIL);

        // 设置mock行为
        when(noticeConfigRpcApi.sendSimpleByRole(role, subject, content)).thenReturn(response);

        // 执行测试
        String result = systemRpcClient.sendSimpleByRole(role, subject, content);

        // 验证结果
        assertNull(result);
        verify(noticeConfigRpcApi).sendSimpleByRole(role, subject, content);
    }

    @Test
    void testSendEmailByBusinessTypeAndRole_Success() {
        // 准备测试数据
        String businessType = "alarm";
        List<String> roleList = new ArrayList<>();
        roleList.add("admin");
        String businessKey = "key1";
        Boolean includeHistoricalReceivers = true;
        String subject = "Test Subject";
        String template = "Test Template";
        AlarmInfo alarmInfo = AlarmInfo.builder().build();
        String resultStr = "success";
        R<String> response = new R<>(resultStr);

        // 设置mock行为
        when(noticeConfigRpcApi.sendEmailByBusinessTypeAndRole(
                businessType, roleList, businessKey, includeHistoricalReceivers, subject, template, alarmInfo))
                .thenReturn(response);

        // 执行测试
        String result = systemRpcClient.sendEmailByBusinessTypeAndRole(
                businessType, roleList, businessKey, includeHistoricalReceivers, subject, template, alarmInfo);

        // 验证结果
        assertNotNull(result);
        assertEquals(resultStr, result);
        verify(noticeConfigRpcApi).sendEmailByBusinessTypeAndRole(
                businessType, roleList, businessKey, includeHistoricalReceivers, subject, template, alarmInfo);
    }

    @Test
    void testSendEmailByBusinessTypeAndRole_Failure() {
        // 准备测试数据
        String businessType = "alarm";
        List<String> roleList = new ArrayList<>();
        roleList.add("admin");
        String businessKey = "key1";
        Boolean includeHistoricalReceivers = true;
        String subject = "Test Subject";
        String template = "Test Template";
        AlarmInfo alarmInfo = AlarmInfo.builder().build();
        R<String> response = new R<>();
        response.setCode(R.FAIL);

        // 设置mock行为
        when(noticeConfigRpcApi.sendEmailByBusinessTypeAndRole(
                businessType, roleList, businessKey, includeHistoricalReceivers, subject, template, alarmInfo))
                .thenReturn(response);

        // 执行测试
        String result = systemRpcClient.sendEmailByBusinessTypeAndRole(
                businessType, roleList, businessKey, includeHistoricalReceivers, subject, template, alarmInfo);

        // 验证结果
        assertNull(result);
        verify(noticeConfigRpcApi).sendEmailByBusinessTypeAndRole(
                businessType, roleList, businessKey, includeHistoricalReceivers, subject, template, alarmInfo);
    }
}