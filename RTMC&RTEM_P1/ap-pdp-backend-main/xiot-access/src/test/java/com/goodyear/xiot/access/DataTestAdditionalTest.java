package com.goodyear.xiot.access;

import com.goodyear.xiot.access.csv.UnifiedCsvParser;
import com.goodyear.xiot.access.dataGenerator.Elec1000MsMessageGenerator;
import com.goodyear.xiot.access.dataGenerator.ElectricityMessageGenerator;
import com.goodyear.xiot.access.dataGenerator.PhMessageGenerator;
import com.goodyear.xiot.access.dataGenerator.PressureMessageGenerator;
import com.goodyear.xiot.access.dto.ElcMsData;
import com.goodyear.xiot.access.dto.PHData;
import com.goodyear.xiot.access.dto.RtemData;
import com.goodyear.xiot.access.kafka.KafkaBatchSender;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.kafka.core.KafkaTemplate;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DataTestAdditionalTest {

    @InjectMocks
    private DataTest dataTest;

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @Mock
    private PHDataUpdater phDataUpdater;

    @Mock
    private KafkaBatchSender kafkaBatchSender;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        
        // 使用反射注入依赖
        dataTest = new DataTest(kafkaTemplate);
        
        // 使用反射设置私有字段
        setPrivateField("phDataUpdater", phDataUpdater);
        
        // 设置测试用的目录路径
        setPrivateField("PRESSURE_PH_DIR", "test/ext3/");
        setPrivateField("ELECTRICITY_DIR", "test/rtem/");
        setPrivateField("ELECTRICITY_MS_DIR", "test/elcm/");
    }

    // 使用反射设置私有字段的值
    private void setPrivateField(String fieldName, Object value) throws Exception {
        java.lang.reflect.Field field = DataTest.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(dataTest, value);
    }

    @Test
    void testParseTimestampFromFileWithFormat1() {
        // 准备测试数据
        File file = new File("test_20231201_123045.csv");

        // 调用被测试方法
        String result = dataTest.parseTimestampFromFile(file);

        // 验证结果
        assertEquals("20231201123045", result);
    }

    @Test
    void testParseTimestampFromFileWithFormat2() {
        // 准备测试数据
        File file = new File("test_2023-12-01-12-30-45.csv");

        // 调用被测试方法
        String result = dataTest.parseTimestampFromFile(file);

        // 验证结果
        assertEquals("20231201123045", result);
    }

    @Test
    void testParseTimestampFromFileWithInvalidFormat() {
        // 准备测试数据
        File file = new File("test_invalid_format.txt");

        // 调用被测试方法
        String result = dataTest.parseTimestampFromFile(file);

        // 验证结果
        assertNull(result);
    }

    @Test
    void testValidateTimestampWithValidTimestamp() {
        // 准备测试数据
        String validTimestamp = "20231201123045";

        // 使用反射调用私有方法
        String result = invokePrivateMethod("validateTimestamp", new Class[]{String.class}, validTimestamp);

        // 验证结果
        assertEquals(validTimestamp, result);
    }

    @Test
    void testValidateTimestampWithInvalidLength() {
        // 准备测试数据
        String invalidTimestamp = "202312011230"; // 少了秒的部分

        // 使用反射调用私有方法
        String result = invokePrivateMethod("validateTimestamp", new Class[]{String.class}, invalidTimestamp);

        // 验证结果
        assertNull(result);
    }

    @Test
    void testValidateTimestampWithInvalidDate() {
        // 准备测试数据 - 13月是无效月份
        String invalidTimestamp = "20231301123045";

        // 使用反射调用私有方法
        String result = invokePrivateMethod("validateTimestamp", new Class[]{String.class}, invalidTimestamp);

        // 验证结果
        assertNull(result);
    }

    @Test
    void testCalculateOptimalThreadCount() {
        // 测试不同的文件数量
        int threadCount1 = invokePrivateMethod("calculateOptimalThreadCount", new Class[]{int.class}, 10);
        int threadCount2 = invokePrivateMethod("calculateOptimalThreadCount", new Class[]{int.class}, 100);
        int threadCount3 = invokePrivateMethod("calculateOptimalThreadCount", new Class[]{int.class}, 1000);

        // 验证结果在合理范围内
        assertTrue(threadCount1 >= 4);
        assertTrue(threadCount2 >= 4);
        assertTrue(threadCount3 >= 4);
    }

    @Test
    void testPartitionList() {
        // 准备测试数据
        List<Integer> list = Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
        int partitionSize = 3;

        // 调用被测试方法
        List<List<Integer>> result = invokePrivateMethod("partitionList", new Class[]{List.class, int.class}, list, partitionSize);

        // 验证结果
        assertNotNull(result);
        assertEquals(4, result.size()); // 应该分为4个分区
        assertEquals(3, result.get(0).size()); // 第一个分区应该有3个元素
        assertEquals(3, result.get(1).size()); // 第二个分区应该有3个元素
        assertEquals(3, result.get(2).size()); // 第三个分区应该有3个元素
        assertEquals(1, result.get(3).size()); // 第四个分区应该有1个元素
    }

    @Test
    void testWithRedisRetrySuccessAtFirstAttempt() throws Exception {
        // 准备测试数据
        Callable<String> action = mock(Callable.class);
        when(action.call()).thenReturn("success");

        // 调用被测试方法
        String result = invokePrivateMethod("withRedisRetry", new Class[]{Callable.class}, action);

        // 验证结果
        assertEquals("success", result);
        verify(action, times(1)).call();
    }

    @Test
    void testWithRedisRetrySuccessAfterRetry() throws Exception {
        // 准备测试数据
        Callable<String> action = mock(Callable.class);
        when(action.call())
                .thenThrow(new RedisConnectionFailureException("Redis connection failed"))
                .thenReturn("success");

        // 调用被测试方法
        String result = invokePrivateMethod("withRedisRetry", new Class[]{Callable.class}, action);

        // 验证结果
        assertEquals("success", result);
        verify(action, times(2)).call();
    }

    @Test
    void testWithRedisRetryMaxAttemptsExceeded() throws Exception {
        // 准备测试数据
        Callable<String> action = mock(Callable.class);
        when(action.call()).thenThrow(new RedisConnectionFailureException("Redis connection failed"));

        // 调用被测试方法并期待异常
        assertThrows(RuntimeException.class, () -> {
            invokePrivateMethod("withRedisRetry", new Class[]{Callable.class}, action);
        });
        
        // 验证调用了3次（重试次数）
        verify(action, times(3)).call();
    }

    @Test
    void testProcessExtData() {
        // 准备测试数据
        Map<String, List<?>> data = new HashMap<>();
        List<PHData> phDataList = new ArrayList<>();
        PHData phData = new PHData();
        phData.setEquipment("test_equipment");
        phDataList.add(phData);
        data.put("EXT3", phDataList);

        // Mock静态方法
        try (MockedStatic<PhMessageGenerator> phMessageGeneratorMock = mockStatic(PhMessageGenerator.class);
             MockedStatic<PressureMessageGenerator> pressureMessageGeneratorMock = mockStatic(PressureMessageGenerator.class)) {
            
            List<PropertyPostMessage> phMessages = new ArrayList<>();
            phMessages.add(new PropertyPostMessage());
            List<PropertyPostMessage> pressureMessages = new ArrayList<>();
            pressureMessages.add(new PropertyPostMessage());
            
            phMessageGeneratorMock.when(() -> PhMessageGenerator.createPhMessages(any(PHData.class)))
                    .thenReturn(phMessages);
            pressureMessageGeneratorMock.when(() -> PressureMessageGenerator.createPressureMessages(any(PHData.class)))
                    .thenReturn(pressureMessages);

            // 调用被测试方法
            Collection<? extends PropertyPostMessage> result = invokePrivateMethod(
                    "processExtData", new Class[]{Map.class}, data);

            // 验证结果
            assertNotNull(result);
            assertEquals(2, result.size()); // 一个PH消息 + 一个压力消息
        }
    }

    @Test
    void testProcessEmixData() {
        // 准备测试数据
        Map<String, List<?>> data = new HashMap<>();
        List<RtemData> rtemDataList = new ArrayList<>();
        RtemData rtemData = new RtemData();
        rtemData.setEquipment("test_equipment");
        rtemDataList.add(rtemData);
        data.put("RTEM", rtemDataList);

        // Mock静态方法
        try (MockedStatic<ElectricityMessageGenerator> electricityMessageGeneratorMock = mockStatic(ElectricityMessageGenerator.class)) {
            List<PropertyPostMessage> messages = new ArrayList<>();
            messages.add(new PropertyPostMessage());
            
            electricityMessageGeneratorMock.when(() -> ElectricityMessageGenerator.createAllElectricityMessages(any(RtemData.class)))
                    .thenReturn(messages);

            // 调用被测试方法
            Collection<? extends PropertyPostMessage> result = invokePrivateMethod(
                    "processEmixData", new Class[]{Map.class}, data);

            // 验证结果
            assertNotNull(result);
            assertEquals(1, result.size());
        }
    }

    @Test
    void testProcessELCData() {
        // 准备测试数据
        Map<String, List<?>> data = new HashMap<>();
        List<ElcMsData> elcMsDataList = new ArrayList<>();
        ElcMsData elcMsData = new ElcMsData();
        elcMsData.setEquipment("test_equipment");
        elcMsDataList.add(elcMsData);
        data.put("ELCM", elcMsDataList);

        // Mock静态方法
        try (MockedStatic<Elec1000MsMessageGenerator> elec1000MsMessageGeneratorMock = mockStatic(Elec1000MsMessageGenerator.class)) {
            List<PropertyPostMessage> messages = new ArrayList<>();
            messages.add(new PropertyPostMessage());
            
            elec1000MsMessageGeneratorMock.when(() -> Elec1000MsMessageGenerator.createMessages(any(ElcMsData.class)))
                    .thenReturn(messages);

            // 调用被测试方法
            Collection<? extends PropertyPostMessage> result = invokePrivateMethod(
                    "processELCData", new Class[]{Map.class}, data);

            // 验证结果
            assertNotNull(result);
            assertEquals(1, result.size());
        }
    }

    // 使用反射调用私有方法的辅助方法
    @SuppressWarnings("unchecked")
    private <T> T invokePrivateMethod(String methodName, Class<?>[] parameterTypes, Object... parameters) {
        try {
            java.lang.reflect.Method method = DataTest.class.getDeclaredMethod(methodName, parameterTypes);
            method.setAccessible(true);
            return (T) method.invoke(dataTest, parameters);
        } catch (Exception e) {
            throw new RuntimeException("Failed to invoke private method: " + methodName, e);
        }
    }
}