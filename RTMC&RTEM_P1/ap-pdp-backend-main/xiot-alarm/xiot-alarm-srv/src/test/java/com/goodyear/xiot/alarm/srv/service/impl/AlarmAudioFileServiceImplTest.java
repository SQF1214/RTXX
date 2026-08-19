package com.goodyear.xiot.alarm.srv.service.impl;

import com.goodyear.xiot.alarm.srv.mapper.AlarmAudioFileMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;

import static org.junit.jupiter.api.Assertions.*;

class AlarmAudioFileServiceImplTest {

    @InjectMocks
    private AlarmAudioFileServiceImpl alarmAudioFileServiceImpl;

    @Mock
    private AlarmAudioFileMapper alarmAudioFileMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        // 设置baseMapper字段
        try {
            java.lang.reflect.Field baseMapperField = 
                com.baomidou.mybatisplus.extension.service.impl.ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(alarmAudioFileServiceImpl, alarmAudioFileMapper);
        } catch (Exception e) {
            fail("Failed to set baseMapper field: " + e.getMessage());
        }
    }

    @Test
    void testConstructor() {
        assertNotNull(alarmAudioFileServiceImpl);
    }
}