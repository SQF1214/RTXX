package com.goodyear.xiot.alarm.srv.interceptor;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ContextInterceptorTest {

    private ContextInterceptor contextInterceptor;

    @Mock
    private HttpServletResponse response;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        contextInterceptor = new ContextInterceptor();
    }

    @Test
    void testPreHandle_WithValidUserHeader() throws Exception {
        // 清理BizContext以确保测试环境干净
        BizContext.clear();
        
        // 准备测试数据
        JSONObject userJsonObject = new JSONObject();
        userJsonObject.put("userId", "123");
        userJsonObject.put("tenantId", "456");
        userJsonObject.put("authorities", JSONArray.parseArray("[\"ROLE_ADMIN\"]"));
        userJsonObject.put("groupIdList", JSONArray.parseArray("[1, 2, 3]"));

        String userStr = userJsonObject.toJSONString();

        // 创建一个真实的HttpServletRequest实现
        HttpServletRequest request = mock(HttpServletRequest.class);
        HandlerMethod handlerMethod = mock(HandlerMethod.class);

        // 设置mock行为
        when(request.getHeader("user")).thenReturn(userStr);
        when(request.getRequestURL()).thenReturn(new StringBuffer("http://localhost/test"));

        // 执行测试
        boolean result = contextInterceptor.preHandle(request, response, handlerMethod);

        // 验证结果
        assertTrue(result);
        assertEquals(123L, BizContext.getUserId());
        assertEquals(456L, BizContext.getTenantId());
        assertEquals("ROLE_ADMIN", BizContext.getRoleList().get(0));
        assertEquals(3, BizContext.getGroupIdList().size());
    }

    @Test
    void testPreHandle_WithoutUserHeader() throws Exception {
        // 清理BizContext以确保测试环境干净
        BizContext.clear();
        
        // 创建一个真实的HttpServletRequest实现
        HttpServletRequest request = mock(HttpServletRequest.class);
        HandlerMethod handlerMethod = mock(HandlerMethod.class);
        
        // 设置mock行为
        when(request.getHeader("user")).thenReturn(null);
        when(request.getRequestURL()).thenReturn(new StringBuffer("http://localhost/test"));

        // 执行测试
        boolean result = contextInterceptor.preHandle(request, response, handlerMethod);

        // 验证结果
        assertTrue(result);
        assertNull(BizContext.getUserId());
        assertNull(BizContext.getTenantId());
        assertNull(BizContext.getRoleList());
        assertNull(BizContext.getGroupIdList());
    }

    @Test
    void testPreHandle_WithInvalidHandler() throws Exception {
        // 清理BizContext以确保测试环境干净
        BizContext.clear();
        
        // 创建一个真实的HttpServletRequest实现
        HttpServletRequest request = mock(HttpServletRequest.class);
        Object handler = new Object();

        // 执行测试
        boolean result = contextInterceptor.preHandle(request, response, handler);

        // 验证结果
        assertFalse(result);
    }

    @Test
    void testAfterCompletion() throws Exception {
        // 设置BizContext
        BizContext.setUserId(123L);
        BizContext.setTenantId(456L);
        BizContext.setRoleList(new ArrayList<>());
        BizContext.setGroupIdList(new ArrayList<>());
        
        // 创建mock对象
        HttpServletRequest request = mock(HttpServletRequest.class);
        Object handler = new Object();

        // 执行测试
        contextInterceptor.afterCompletion(request, response, handler, null);

        // 验证结果
        assertNull(BizContext.getUserId());
        assertNull(BizContext.getTenantId());
        assertNull(BizContext.getRoleList());
        assertNull(BizContext.getGroupIdList());
    }
}