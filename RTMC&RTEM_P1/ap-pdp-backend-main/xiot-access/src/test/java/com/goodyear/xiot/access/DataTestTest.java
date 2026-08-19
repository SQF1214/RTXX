package com.goodyear.xiot.access;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.kafka.core.KafkaTemplate;

class DataTestTest {

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private DataTest dataTest;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        dataTest = new DataTest(kafkaTemplate);
    }

    @Test
    void testConstructor() {
        // 测试构造函数是否正确初始化
        DataTest testData = new DataTest(kafkaTemplate);
        // 如果构造函数没有抛出异常，则测试通过
    }
}