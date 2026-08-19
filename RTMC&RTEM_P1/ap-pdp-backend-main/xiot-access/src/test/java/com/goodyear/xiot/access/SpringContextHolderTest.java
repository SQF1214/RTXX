package com.goodyear.xiot.access;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SpringContextHolderTest {

    private ApplicationContext mockApplicationContext;

    @BeforeEach
    void setUp() {
        mockApplicationContext = mock(ApplicationContext.class);
    }

    @AfterEach
    void tearDown() {
        // 重置静态字段以避免测试间相互影响
        try {
            java.lang.reflect.Field field = SpringContextHolder.class.getDeclaredField("applicationContext");
            field.setAccessible(true);
            field.set(null, null);
        } catch (Exception e) {
            fail("无法重置SpringContextHolder的applicationContext字段: " + e.getMessage());
        }
    }

    @Test
    void testSetApplicationContext() {
        // 创建测试对象
        SpringContextHolder holder = new SpringContextHolder();

        // 调用被测试方法
        assertDoesNotThrow(() -> holder.setApplicationContext(mockApplicationContext));

        // 验证applicationContext字段已被设置
        try {
            java.lang.reflect.Field field = SpringContextHolder.class.getDeclaredField("applicationContext");
            field.setAccessible(true);
            ApplicationContext context = (ApplicationContext) field.get(null);
            assertEquals(mockApplicationContext, context);
        } catch (Exception e) {
            fail("无法访问SpringContextHolder的applicationContext字段: " + e.getMessage());
        }
    }

    @Test
    void testGetBeanByName() {
        // 准备测试数据
        String beanName = "testBean";
        Object mockBean = new Object();

        // Mock ApplicationContext行为
        when(mockApplicationContext.getBean(beanName)).thenReturn(mockBean);

        // 设置SpringContextHolder的applicationContext
        SpringContextHolder holder = new SpringContextHolder();
        assertDoesNotThrow(() -> holder.setApplicationContext(mockApplicationContext));

        // 调用被测试方法
        Object result = SpringContextHolder.getBean(beanName);

        // 验证结果
        assertEquals(mockBean, result);
        verify(mockApplicationContext).getBean(beanName);
    }

    @Test
    void testGetBeanByType() {
        // 准备测试数据
        Class<String> beanType = String.class;
        String mockBean = "testString";

        // Mock ApplicationContext行为
        when(mockApplicationContext.getBean(beanType)).thenReturn(mockBean);

        // 设置SpringContextHolder的applicationContext
        SpringContextHolder holder = new SpringContextHolder();
        assertDoesNotThrow(() -> holder.setApplicationContext(mockApplicationContext));

        // 调用被测试方法
        String result = SpringContextHolder.getBean(beanType);

        // 验证结果
        assertEquals(mockBean, result);
        verify(mockApplicationContext).getBean(beanType);
    }

    @Test
    void testGetBeanByNameAndType() {
        // 准备测试数据
        String beanName = "testBean";
        Class<String> beanType = String.class;
        String mockBean = "testString";

        // Mock ApplicationContext行为
        when(mockApplicationContext.getBean(beanName, beanType)).thenReturn(mockBean);

        // 设置SpringContextHolder的applicationContext
        SpringContextHolder holder = new SpringContextHolder();
        assertDoesNotThrow(() -> holder.setApplicationContext(mockApplicationContext));

        // 调用被测试方法
        String result = SpringContextHolder.getBean(beanName, beanType);

        // 验证结果
        assertEquals(mockBean, result);
        verify(mockApplicationContext).getBean(beanName, beanType);
    }

    @Test
    void testGetBeanByNameWhenApplicationContextNotSet() {
        // 调用被测试方法，应该抛出NullPointerException
        assertThrows(NullPointerException.class, () -> SpringContextHolder.getBean("testBean"));
    }

    @Test
    void testGetBeanByTypeWhenApplicationContextNotSet() {
        // 调用被测试方法，应该抛出NullPointerException
        assertThrows(NullPointerException.class, () -> SpringContextHolder.getBean(String.class));
    }

    @Test
    void testGetBeanByNameAndTypeWhenApplicationContextNotSet() {
        // 调用被测试方法，应该抛出NullPointerException
        assertThrows(NullPointerException.class, () -> SpringContextHolder.getBean("testBean", String.class));
    }
}