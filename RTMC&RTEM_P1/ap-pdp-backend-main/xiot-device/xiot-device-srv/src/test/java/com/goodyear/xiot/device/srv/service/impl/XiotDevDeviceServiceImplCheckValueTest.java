package com.goodyear.xiot.device.srv.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevDeviceServiceImplCheckValueTest {

    @InjectMocks
    private XiotDevDeviceServiceImpl xiotDevDeviceService;

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        
        // Mock BizContext static methods
        try {
            MockedStatic<BizContext> bizContextMock = Mockito.mockStatic(BizContext.class);
            bizContextMock.when(BizContext::getTenantIdAsString).thenReturn("test_tenant");
        } catch (Exception e) {
            // Ignore exceptions in static mocking
        }
    }

    @Test
    void testCheckValueWithInvalidCheckType() throws Exception {
        // Given
        JSONObject prop = new JSONObject();
        Object value = "test";
        String checkType = "invalid_type";

        // When & Then
        Method checkValueMethod = xiotDevDeviceService.getClass().getDeclaredMethod("checkValue", JSONObject.class, Object.class, String.class);
        checkValueMethod.setAccessible(true);
        
        InvocationTargetException exception = assertThrows(InvocationTargetException.class, () -> {
            checkValueMethod.invoke(xiotDevDeviceService, prop, value, checkType);
        });
        
        assertTrue(exception.getCause() instanceof IllegalArgumentException);
        assertTrue(exception.getCause().getMessage().contains("系统内部错误：参数传递错误"));
    }

    @Test
    void testCheckValueWithBoolTypeValidValues() throws Exception {
        // Given
        JSONObject prop = new JSONObject();
        JSONObject dataType = new JSONObject();
        dataType.put(MetaDataConstant.MODEL_TYPE, MetaDataConstant.METADATA_DATATYPE_BOOL);
        prop.put(MetaDataConstant.PROPERTY_DATATYPE, dataType);

        // When
        Method checkValueMethod = xiotDevDeviceService.getClass().getDeclaredMethod(
                "checkValue", JSONObject.class, Object.class, String.class);
        checkValueMethod.setAccessible(true);
        
        Object result1 = checkValueMethod.invoke(xiotDevDeviceService, prop, "0", MetaDataConstant.METADATA_TYPE_PROPERTY);
        Object result2 = checkValueMethod.invoke(xiotDevDeviceService, prop, "1", MetaDataConstant.METADATA_TYPE_PROPERTY);

        // Then
        assertEquals("0", result1);
        assertEquals("1", result2);
    }

    @Test
    void testCheckValueWithBoolTypeInvalidValue() throws Exception {
        // Given
        JSONObject prop = new JSONObject();
        JSONObject dataType = new JSONObject();
        dataType.put(MetaDataConstant.MODEL_TYPE, MetaDataConstant.METADATA_DATATYPE_BOOL);
        prop.put(MetaDataConstant.PROPERTY_DATATYPE, dataType);

        // When & Then
        Method checkValueMethod = xiotDevDeviceService.getClass().getDeclaredMethod(
                "checkValue", JSONObject.class, Object.class, String.class);
        checkValueMethod.setAccessible(true);
        
        InvocationTargetException exception = assertThrows(InvocationTargetException.class, () -> {
            checkValueMethod.invoke(xiotDevDeviceService, prop, "2", MetaDataConstant.METADATA_TYPE_PROPERTY);
        });
        
        assertTrue(exception.getCause() instanceof IllegalArgumentException);
        assertTrue(exception.getCause().getMessage().contains("bool类型属性校验失败：值必须为0/1"));
    }

    @Test
    void testCheckValueWithEnumTypeValidValue() throws Exception {
        // Given
        JSONObject prop = new JSONObject();
        JSONObject dataType = new JSONObject();
        dataType.put(MetaDataConstant.MODEL_TYPE, MetaDataConstant.METADATA_DATATYPE_ENUM);
        JSONObject specs = new JSONObject();
        specs.put("value1", "description1");
        specs.put("value2", "description2");
        dataType.put(MetaDataConstant.MODEL_SPECS, specs);
        prop.put(MetaDataConstant.PROPERTY_DATATYPE, dataType);

        // When
        Method checkValueMethod = xiotDevDeviceService.getClass().getDeclaredMethod(
                "checkValue", JSONObject.class, Object.class, String.class);
        checkValueMethod.setAccessible(true);
        Object result = checkValueMethod.invoke(xiotDevDeviceService, prop, "value1", MetaDataConstant.METADATA_TYPE_PROPERTY);

        // Then
        assertEquals("value1", result);
    }

    @Test
    void testCheckValueWithEnumTypeInvalidValue() throws Exception {
        // Given
        JSONObject prop = new JSONObject();
        JSONObject dataType = new JSONObject();
        dataType.put(MetaDataConstant.MODEL_TYPE, MetaDataConstant.METADATA_DATATYPE_ENUM);
        JSONObject specs = new JSONObject();
        specs.put("value1", "description1");
        dataType.put(MetaDataConstant.MODEL_SPECS, specs);
        prop.put(MetaDataConstant.PROPERTY_DATATYPE, dataType);

        // When & Then
        Method checkValueMethod = xiotDevDeviceService.getClass().getDeclaredMethod(
                "checkValue", JSONObject.class, Object.class, String.class);
        checkValueMethod.setAccessible(true);
        
        InvocationTargetException exception = assertThrows(InvocationTargetException.class, () -> {
            checkValueMethod.invoke(xiotDevDeviceService, prop, "invalid_value", MetaDataConstant.METADATA_TYPE_PROPERTY);
        });
        
        assertTrue(exception.getCause() instanceof IllegalArgumentException);
        assertTrue(exception.getCause().getMessage().contains("枚举类型属性校验失败：值必须属于枚举类型"));
    }

    @Test
    void testCheckValueWithIntTypeInRange() throws Exception {
        // Given
        JSONObject prop = new JSONObject();
        JSONObject dataType = new JSONObject();
        dataType.put(MetaDataConstant.MODEL_TYPE, MetaDataConstant.METADATA_DATATYPE_INT);
        JSONObject specs = new JSONObject();
        specs.put(MetaDataConstant.MODEL_INT_MIN, 0);
        specs.put(MetaDataConstant.MODEL_INT_MAX, 100);
        specs.put(MetaDataConstant.MODEL_INT_STEP, 1);
        dataType.put(MetaDataConstant.MODEL_SPECS, specs);
        prop.put(MetaDataConstant.PROPERTY_DATATYPE, dataType);

        // When
        Method checkValueMethod = xiotDevDeviceService.getClass().getDeclaredMethod(
                "checkValue", JSONObject.class, Object.class, String.class);
        checkValueMethod.setAccessible(true);
        Object result = checkValueMethod.invoke(xiotDevDeviceService, prop, "50", MetaDataConstant.METADATA_TYPE_PROPERTY);

        // Then
        assertEquals("50", result);
    }

    @Test
    void testCheckValueWithIntTypeOutOfRange() throws Exception {
        // Given
        JSONObject prop = new JSONObject();
        JSONObject dataType = new JSONObject();
        dataType.put(MetaDataConstant.MODEL_TYPE, MetaDataConstant.METADATA_DATATYPE_INT);
        JSONObject specs = new JSONObject();
        specs.put(MetaDataConstant.MODEL_INT_MIN, 0);
        specs.put(MetaDataConstant.MODEL_INT_MAX, 100);
        specs.put(MetaDataConstant.MODEL_INT_STEP, 1);
        dataType.put(MetaDataConstant.MODEL_SPECS, specs);
        prop.put(MetaDataConstant.PROPERTY_DATATYPE, dataType);

        // When & Then
        Method checkValueMethod = xiotDevDeviceService.getClass().getDeclaredMethod(
                "checkValue", JSONObject.class, Object.class, String.class);
        checkValueMethod.setAccessible(true);
        
        InvocationTargetException exception = assertThrows(InvocationTargetException.class, () -> {
            checkValueMethod.invoke(xiotDevDeviceService, prop, "150", MetaDataConstant.METADATA_TYPE_PROPERTY);
        });
        
        assertTrue(exception.getCause() instanceof IllegalArgumentException);
        assertTrue(exception.getCause().getMessage().contains("整数类型属性校验失败：值超出范围"));
    }

    @Test
    void testCheckValueWithFloatTypeInRange() throws Exception {
        // Given
        JSONObject prop = new JSONObject();
        JSONObject dataType = new JSONObject();
        dataType.put(MetaDataConstant.MODEL_TYPE, MetaDataConstant.METADATA_DATATYPE_FLOAT);
        JSONObject specs = new JSONObject();
        specs.put(MetaDataConstant.MODEL_INT_MIN, 0.0);
        specs.put(MetaDataConstant.MODEL_INT_MAX, 100.0);
        dataType.put(MetaDataConstant.MODEL_SPECS, specs);
        prop.put(MetaDataConstant.PROPERTY_DATATYPE, dataType);

        // When
        Method checkValueMethod = xiotDevDeviceService.getClass().getDeclaredMethod(
                "checkValue", JSONObject.class, Object.class, String.class);
        checkValueMethod.setAccessible(true);
        Object result = checkValueMethod.invoke(xiotDevDeviceService, prop, "50.5", MetaDataConstant.METADATA_TYPE_PROPERTY);

        // Then
        assertEquals("50.5", result);
    }

    @Test
    void testCheckValueWithTextTypeWithinLength() throws Exception {
        // Given
        JSONObject prop = new JSONObject();
        JSONObject dataType = new JSONObject();
        dataType.put(MetaDataConstant.MODEL_TYPE, MetaDataConstant.METADATA_DATATYPE_TEXT);
        JSONObject specs = new JSONObject();
        specs.put(MetaDataConstant.MODEL_TEXT_LENGTH, 10);
        dataType.put(MetaDataConstant.MODEL_SPECS, specs);
        prop.put(MetaDataConstant.PROPERTY_DATATYPE, dataType);

        // When
        Method checkValueMethod = xiotDevDeviceService.getClass().getDeclaredMethod(
                "checkValue", JSONObject.class, Object.class, String.class);
        checkValueMethod.setAccessible(true);
        Object result = checkValueMethod.invoke(xiotDevDeviceService, prop, "short", MetaDataConstant.METADATA_TYPE_PROPERTY);

        // Then
        assertEquals("short", result);
    }

    @Test
    void testCheckValueWithTextTypeExceedingLength() throws Exception {
        // Given
        JSONObject prop = new JSONObject();
        JSONObject dataType = new JSONObject();
        dataType.put(MetaDataConstant.MODEL_TYPE, MetaDataConstant.METADATA_DATATYPE_TEXT);
        JSONObject specs = new JSONObject();
        specs.put(MetaDataConstant.MODEL_TEXT_LENGTH, 5);
        dataType.put(MetaDataConstant.MODEL_SPECS, specs);
        prop.put(MetaDataConstant.PROPERTY_DATATYPE, dataType);

        // When
        Method checkValueMethod = xiotDevDeviceService.getClass().getDeclaredMethod(
                "checkValue", JSONObject.class, Object.class, String.class);
        checkValueMethod.setAccessible(true);
        Object result = checkValueMethod.invoke(xiotDevDeviceService, prop, "this is too long", MetaDataConstant.METADATA_TYPE_PROPERTY);

        // Then
        assertEquals("this ", result); // Should be truncated to 5 characters
    }

    @Test
    void testCheckValueWithTimeTypeValidTimestamp() throws Exception {
        // Given
        JSONObject prop = new JSONObject();
        JSONObject dataType = new JSONObject();
        dataType.put(MetaDataConstant.MODEL_TYPE, MetaDataConstant.METADATA_DATATYPE_TIME);
        prop.put(MetaDataConstant.PROPERTY_DATATYPE, dataType);

        // When
        Method checkValueMethod = xiotDevDeviceService.getClass().getDeclaredMethod(
                "checkValue", JSONObject.class, Object.class, String.class);
        checkValueMethod.setAccessible(true);
        Object result = checkValueMethod.invoke(xiotDevDeviceService, prop, "1234567890123", MetaDataConstant.METADATA_TYPE_PROPERTY);

        // Then
        assertEquals("1234567890123", result);
    }

    @Test
    void testCheckValueWithTimeTypeInvalidTimestamp() throws Exception {
        // Given
        JSONObject prop = new JSONObject();
        JSONObject dataType = new JSONObject();
        dataType.put(MetaDataConstant.MODEL_TYPE, MetaDataConstant.METADATA_DATATYPE_TIME);
        prop.put(MetaDataConstant.PROPERTY_DATATYPE, dataType);

        // When & Then
        Method checkValueMethod = xiotDevDeviceService.getClass().getDeclaredMethod(
                "checkValue", JSONObject.class, Object.class, String.class);
        checkValueMethod.setAccessible(true);
        
        InvocationTargetException exception = assertThrows(InvocationTargetException.class, () -> {
            checkValueMethod.invoke(xiotDevDeviceService, prop, "invalid_timestamp", MetaDataConstant.METADATA_TYPE_PROPERTY);
        });
        
        assertTrue(exception.getCause() instanceof IllegalArgumentException);
        assertTrue(exception.getCause().getMessage().contains("时间类型属性校验失败：时间戳出现非数字字符"));
    }

    @Test
    void testCheckValueWithStructTypeValid() throws Exception {
        // Given
        JSONObject prop = new JSONObject();
        JSONObject dataType = new JSONObject();
        dataType.put(MetaDataConstant.MODEL_TYPE, MetaDataConstant.METADATA_DATATYPE_STRUCT);
        prop.put(MetaDataConstant.PROPERTY_DATATYPE, dataType);

        // Create struct definition
        JSONObject structElement = new JSONObject();
        structElement.put(MetaDataConstant.MODEL_METRIC, "subField");
        JSONObject subFieldType = new JSONObject();
        subFieldType.put(MetaDataConstant.MODEL_TYPE, MetaDataConstant.METADATA_DATATYPE_TEXT);
        JSONObject subFieldSpecs = new JSONObject();
        subFieldSpecs.put(MetaDataConstant.MODEL_TEXT_LENGTH, 10);
        subFieldType.put(MetaDataConstant.MODEL_SPECS, subFieldSpecs);
        structElement.put(MetaDataConstant.PROPERTY_DATATYPE, subFieldType);
        
        prop.put(MetaDataConstant.MODEL_STRUCT, new JSONObject[]{structElement});

        // Create struct value
        HashMap<String, Object> structValue = new HashMap<>();
        structValue.put("subField", "valid_value");

        // When
        Method checkValueMethod = xiotDevDeviceService.getClass().getDeclaredMethod(
                "checkValue", JSONObject.class, Object.class, String.class);
        checkValueMethod.setAccessible(true);
        Object result = checkValueMethod.invoke(xiotDevDeviceService, prop, structValue, MetaDataConstant.METADATA_TYPE_PROPERTY);

        // Then
        assertNotNull(result);
        assertTrue(result instanceof HashMap);
    }

    @Test
    void testCheckValueWithStructTypeInvalid() throws Exception {
        // Given
        JSONObject prop = new JSONObject();
        JSONObject dataType = new JSONObject();
        dataType.put(MetaDataConstant.MODEL_TYPE, MetaDataConstant.METADATA_DATATYPE_STRUCT);
        prop.put(MetaDataConstant.PROPERTY_DATATYPE, dataType);

        // When & Then
        Method checkValueMethod = xiotDevDeviceService.getClass().getDeclaredMethod(
                "checkValue", JSONObject.class, Object.class, String.class);
        checkValueMethod.setAccessible(true);
        
        InvocationTargetException exception = assertThrows(InvocationTargetException.class, () -> {
            checkValueMethod.invoke(xiotDevDeviceService, prop, "invalid_struct", MetaDataConstant.METADATA_TYPE_PROPERTY);
        });
        
        assertTrue(exception.getCause() instanceof IllegalArgumentException);
        assertTrue(exception.getCause().getMessage().contains("结构体类型属性校验失败：结构体类型数据传入不正确"));
    }

    @Test
    void testCheckValueWithUnsupportedType() throws Exception {
        // Given
        JSONObject prop = new JSONObject();
        JSONObject dataType = new JSONObject();
        dataType.put(MetaDataConstant.MODEL_TYPE, "unsupported_type");
        prop.put(MetaDataConstant.PROPERTY_DATATYPE, dataType);

        // When & Then
        Method checkValueMethod = xiotDevDeviceService.getClass().getDeclaredMethod(
                "checkValue", JSONObject.class, Object.class, String.class);
        checkValueMethod.setAccessible(true);
        
        InvocationTargetException exception = assertThrows(InvocationTargetException.class, () -> {
            checkValueMethod.invoke(xiotDevDeviceService, prop, "value", MetaDataConstant.METADATA_TYPE_PROPERTY);
        });
        
        assertTrue(exception.getCause() instanceof IllegalStateException);
        assertTrue(exception.getCause().getMessage().contains("物模型属性值校验异常：未识别的属性类型type=unsupported_type"));
    }
}