package com.goodyear.xiot.alarm.srv.web.frontend;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.srv.client.SystemRpcClient;
import com.goodyear.xiot.alarm.srv.entity.AlarmAudioFile;
import com.goodyear.xiot.alarm.srv.mapper.AlarmAudioFileMapper;
import com.goodyear.xiot.alarm.srv.service.AlarmAudioFileService;
import com.goodyear.xiot.alarm.srv.service.FileUploadService;
import com.goodyear.xiot.base.dto.R;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AlarmAudioFileControllerTest {

    @InjectMocks
    private AlarmAudioFileController alarmAudioFileController;

    @Mock
    private AlarmAudioFileService alarmAudioFileService;
    
    @Mock
    private FileUploadService fileUploadService;
    
    @Mock
    private AlarmAudioFileMapper alarmAudioFileMapper;
    
    @Mock
    private SystemRpcClient systemRpcClient;
    
    @Mock
    private Resource resource;
    
    @Mock
    private ResponseEntity<Resource> responseEntity;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testConstructor() {
        assertNotNull(alarmAudioFileController);
    }

    @Test
    void testUploadFile() {
        // 准备测试数据
        MockMultipartFile mockFile = new MockMultipartFile(
                "file",
                "test.mp3",
                "audio/mpeg",
                "test data".getBytes()
        );
        
        Map<String, String> resultMap = new HashMap<>();
        resultMap.put("url", "/path/to/file");
        
        // 设置mock行为
        when(fileUploadService.uploadAudioFile(any(MultipartFile.class), anyString()))
                .thenReturn(resultMap);
        
        // 执行测试
        R<Map<String, String>> result = alarmAudioFileController.uploadFile(mockFile);
        
        // 验证结果
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertEquals(resultMap, result.getData());
        
        // 验证方法调用
        verify(fileUploadService).uploadAudioFile(mockFile, "/opt/xiot-v2/jars/files/");
    }

    @Test
    void testViewFileById() {
        // 准备测试数据
        Long fileId = 1L;
        AlarmAudioFile alarmAudioFile = new AlarmAudioFile();
        alarmAudioFile.setId(fileId);
        alarmAudioFile.setFileName("test.mp3");
        
        // 设置mock行为
        when(alarmAudioFileMapper.selectById(fileId)).thenReturn(alarmAudioFile);
        when(fileUploadService.viewAudioFile(alarmAudioFile)).thenReturn(responseEntity);
        
        // 执行测试
        ResponseEntity<Resource> result = alarmAudioFileController.viewFileById(fileId);
        
        // 验证结果
        assertNotNull(result);
        assertEquals(responseEntity, result);
        
        // 验证方法调用
        verify(alarmAudioFileMapper).selectById(fileId);
        verify(fileUploadService).viewAudioFile(alarmAudioFile);
    }

    @Test
    void testViewFileByUserId() {
        // 准备测试数据
        AlarmAudioFile alarmAudioFile = new AlarmAudioFile();
        alarmAudioFile.setId(1L);
        alarmAudioFile.setFileName("test.mp3");
        
        // 设置mock行为
        when(alarmAudioFileMapper.getEnableAudioByUserId()).thenReturn(alarmAudioFile);
        when(fileUploadService.viewAudioFile(alarmAudioFile)).thenReturn(responseEntity);
        
        // 执行测试
        ResponseEntity<Resource> result = alarmAudioFileController.viewFileByUserId();
        
        // 验证结果
        assertNotNull(result);
        assertEquals(responseEntity, result);
        
        // 验证方法调用
        verify(alarmAudioFileMapper).getEnableAudioByUserId();
        verify(fileUploadService).viewAudioFile(alarmAudioFile);
    }

    @Test
    void testAddAlarmAudioFile() {
        // 准备测试数据
        AlarmAudioFile alarmAudioFile = new AlarmAudioFile();
        alarmAudioFile.setUserId(1L);
        alarmAudioFile.setFileName("test.mp3");
        alarmAudioFile.setIsEnable("1");
        
        Map<Long, String> userMap = new HashMap<>();
        userMap.put(1L, "testUser");
        
        // 设置mock行为
        when(systemRpcClient.getUserIdUsernameMap(anyList())).thenReturn(userMap);
        when(alarmAudioFileService.save(any(AlarmAudioFile.class))).thenReturn(true);
        
        // 执行测试
        R result = alarmAudioFileController.add(alarmAudioFile);
        
        // 验证结果
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(alarmAudioFile.getCreateTime());
        assertNotNull(alarmAudioFile.getUpdateTime());
        
        // 验证方法调用
        verify(alarmAudioFileMapper).setDisableByUser();
        verify(systemRpcClient).getUserIdUsernameMap(anyList());
        verify(alarmAudioFileService).save(any(AlarmAudioFile.class));
    }

    @Test
    void testUpdateAlarmAudioFile() {
        // 准备测试数据
        AlarmAudioFile alarmAudioFile = new AlarmAudioFile();
        alarmAudioFile.setId(1L);
        alarmAudioFile.setUserId(1L);
        alarmAudioFile.setFileName("test.mp3");
        alarmAudioFile.setIsEnable("1");
        
        Map<Long, String> userMap = new HashMap<>();
        userMap.put(1L, "testUser");
        
        // 设置mock行为
        when(systemRpcClient.getUserIdUsernameMap(anyList())).thenReturn(userMap);
        when(alarmAudioFileService.updateById(any(AlarmAudioFile.class))).thenReturn(true);
        
        // 执行测试
        R result = alarmAudioFileController.update(alarmAudioFile);
        
        // 验证结果
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        
        // 验证方法调用
        verify(alarmAudioFileMapper).setDisableByUser();
        verify(systemRpcClient).getUserIdUsernameMap(anyList());
        verify(alarmAudioFileService).updateById(any(AlarmAudioFile.class));
    }

    @Test
    void testDeleteAlarmAudioFile() {
        // 准备测试数据
        Integer fileId = 1;
        
        // 设置mock行为
        when(alarmAudioFileService.removeById(fileId)).thenReturn(true);
        
        // 执行测试
        R result = alarmAudioFileController.deleteGuidanceFile(fileId);
        
        // 验证结果
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        
        // 验证方法调用
        verify(alarmAudioFileService).removeById(fileId);
    }

    @Test
    void testPage() {
        // 准备测试数据
        String search = "test";
        Long current = 1L;
        Long size = 10L;
        
        Page<AlarmAudioFile> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);
        
        // 设置mock行为
        when(alarmAudioFileService.pageByData(any(Page.class), anyString())).thenReturn(page);
        
        // 执行测试
        R<Page<AlarmAudioFile>> result = alarmAudioFileController.page(search, current, size);
        
        // 验证结果
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertEquals(current, result.getData().getCurrent());
        assertEquals(size, result.getData().getSize());
        
        // 验证方法调用
        verify(alarmAudioFileService).pageByData(any(Page.class), eq(search));
    }
}