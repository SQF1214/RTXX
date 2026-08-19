package com.goodyear.xiot.gateway.filter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.Ordered;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RiskPreventionGlobalFilterTest {

    private RiskPreventionGlobalFilter filter;

    @BeforeEach
    void setUp() {
        filter = new RiskPreventionGlobalFilter();
    }

    @Test
    void testConstructor() {
        assertNotNull(filter);
    }

    @Test
    void testGetOrder() {
        assertEquals(1, filter.getOrder());
    }

    @Test
    void testComponentAnnotation() {
        assertTrue(RiskPreventionGlobalFilter.class.isAnnotationPresent(org.springframework.stereotype.Component.class));
    }

    @Test
    void testConfigurationPropertiesAnnotation() {
        assertTrue(RiskPreventionGlobalFilter.class.isAnnotationPresent(ConfigurationProperties.class));
        ConfigurationProperties annotation = RiskPreventionGlobalFilter.class.getAnnotation(ConfigurationProperties.class);
        assertEquals("xss", annotation.prefix());
    }

    @Test
    void testIgnoreUrlsGetterAndSetter() {
        List<String> urls = Arrays.asList("/test1", "/test2");
        filter.setIgnoreUrls(urls);
        assertEquals(urls, filter.getIgnoreUrls());
    }

//    @Test
//    void testXssCleanRuleUtilsConstructorIsPrivate() {
//        // 测试XssCleanRuleUtils构造函数是私有的
//        java.lang.reflect.Constructor<?>[] constructors = XssCleanRuleUtils.class.getDeclaredConstructors();
//        assertEquals(1, constructors.length);
//        assertFalse(constructors[0].canAccess(null));
//    }

    @Test
    void testXssCleanWithNullValue() {
        String result = XssCleanRuleUtils.xssClean(null);
        assertNull(result);
    }

    @Test
    void testXssCleanWithNormalValue() {
        String input = "normal text";
        String result = XssCleanRuleUtils.xssClean(input);
        assertEquals(input, result);
    }

    @Test
    void testXssCleanWithScriptTag() {
        String input = "<script>alert('xss')</script>";
        String result = XssCleanRuleUtils.xssClean(input);
        assertEquals("", result);
    }

    @Test
    void testXssCleanWithLessThanGreaterThan() {
        String input = "<test>";
        String result = XssCleanRuleUtils.xssClean(input);
        assertEquals("&lt;test&gt;", result);
    }
}