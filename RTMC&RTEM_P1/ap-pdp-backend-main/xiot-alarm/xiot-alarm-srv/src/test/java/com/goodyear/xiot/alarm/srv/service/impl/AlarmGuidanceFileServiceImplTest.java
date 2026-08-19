package com.goodyear.xiot.alarm.srv.service.impl;

import com.goodyear.xiot.alarm.srv.mapper.AlarmGuidanceFileMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;

import static org.junit.jupiter.api.Assertions.*;

class AlarmGuidanceFileServiceImplTest {

    @InjectMocks
    private AlarmGuidanceFileServiceImpl alarmGuidanceFileServiceImpl;

    @Mock
    private AlarmGuidanceFileMapper alarmGuidanceFileMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        // 设置baseMapper字段
        try {
            java.lang.reflect.Field baseMapperField = 
                com.baomidou.mybatisplus.extension.service.impl.ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(alarmGuidanceFileServiceImpl, alarmGuidanceFileMapper);
        } catch (Exception e) {
            fail("Failed to set baseMapper field: " + e.getMessage());
        }
    }

    @Test
    void testConstructor() {
        assertNotNull(alarmGuidanceFileServiceImpl);
    }
}